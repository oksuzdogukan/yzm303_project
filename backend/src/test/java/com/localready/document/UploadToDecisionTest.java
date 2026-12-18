package com.localready.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.jayway.jsonpath.JsonPath;
import com.localready.TestcontainersConfiguration;
import com.localready.assessment.Assessment;
import com.localready.assessment.AssessmentService;
import com.localready.assessment.AssessmentStatus;
import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.document.validation.Upload;
import com.localready.evaluation.RequirementSpec;
import com.localready.evaluation.ResultStatus;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.organization.Organization;
import com.localready.organization.OrganizationRepository;
import com.localready.organization.OrganizationType;
import com.localready.organization.Role;
import com.localready.organization.User;
import com.localready.organization.UserRepository;

/**
 * Upload → apply → evaluate → decide with the real modules, PostgreSQL and a real mail server.
 * Only the criteria version is a mock. The HTTP side of apply → decide is in DevProfileFlowTest.
 */
@SpringBootTest(properties = "app.expiry-check.cron=-")
@Import(TestcontainersConfiguration.class)
@Testcontainers
class UploadToDecisionTest {

    private static final byte[] PDF = "%PDF-1.7 iso certificate".getBytes(StandardCharsets.US_ASCII);

    @Container
    static final GenericContainer<?> MAILPIT =
            new GenericContainer<>("axllent/mailpit:latest").withExposedPorts(1025, 8025);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) throws Exception {
        registry.add("spring.mail.host", MAILPIT::getHost);
        registry.add("spring.mail.port", () -> MAILPIT.getMappedPort(1025));
        registry.add("app.storage.root", Files.createTempDirectory("localready-uploads")::toString);
    }

    @MockitoBean CriteriaVersionProvider criteria;

    @Autowired DocumentService documents;
    @Autowired AssessmentService assessments;
    @Autowired OrganizationRepository organizations;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate jdbc;
    @Autowired Clock clock;

    record Requirement(Long id, String name, RuleType ruleType, RuleParams params, boolean mandatory, int weight)
            implements RequirementSpec {
    }

    @Test
    @DisplayName("TC-17 upload, apply, evaluate and decide: decision with reasons and an e-mail")
    void uploadedDocumentLeadsToQualifiedDecisionAndMail() throws Exception {
        LocalDate today = LocalDate.now(clock);
        Organization supplier = organizations.save(new Organization("Yıldız Kaynak", OrganizationType.SUPPLIER));
        User supplierUser = users.save(new User("owner@yildiz.test", "hash", "Ali Yıldız", Role.SUPPLIER, supplier));
        Organization buyer = organizations.save(new Organization("Anadolu Makina", OrganizationType.BUYER));
        User reviewer = users.save(new User("reviewer@anadolu.test", "hash", "Ayşe Kaya", Role.REVIEWER, buyer));
        RuleParams iso = RuleParams.of(Map.of("documentTypes", List.of("ISO_9001"), "minRemainingDays", 30));
        when(criteria.requirementsOf(anyLong())).thenReturn(List.of(
                new Requirement(1L, "ISO 9001 must be valid", RuleType.DOCUMENT_VALID, iso, true, 1)));
        when(criteria.ownerOrganizationOf(anyLong())).thenReturn(buyer.getId());
        when(criteria.isAvailableForNewApplication(anyLong())).thenReturn(true);

        Document uploaded = documents.upload(supplier.getId(),
                new Upload("ISO_9001", today.minusYears(1), today.plusYears(2), "iso-9001.pdf", PDF),
                supplierUser.getId());
        long id = assessments.apply(supplier.getId(), 20L, supplierUser.getId()).id();
        assessments.submit(id, supplierUser.getId());
        assessments.startReview(id, reviewer.getId());
        assessments.runEvaluation(id, reviewer.getId());
        assessments.decide(id, reviewer.getId());

        Assessment decided = assessments.get(id);
        assertThat(decided.status()).isEqualTo(AssessmentStatus.QUALIFIED);
        assertThat(decided.effectiveResults()).singleElement().satisfies(result -> {
            assertThat(result.status()).isEqualTo(ResultStatus.MET);
            assertThat(result.result().reason()).startsWith("Valid: ISO_9001");
        });
        assertThat(decided.documentSnapshot()).singleElement().satisfies(snapshot -> {
            assertThat(snapshot.documentId()).isEqualTo(uploaded.id());
            assertThat(snapshot.sha256()).isEqualTo(uploaded.sha256());       // the uploaded file was used
        });

        String mails = mailpit("/api/v1/messages");
        assertThat(JsonPath.<List<String>>read(mails, "$.messages[*].To[*].Address")).contains("owner@yildiz.test");
        assertThat(JsonPath.<List<String>>read(mails, "$.messages[*].Subject"))
                .contains("Decision on application #" + id);
        assertThat(jdbc.queryForList("select subject from notification where user_id = ?",
                String.class, supplierUser.getId())).containsExactly("Decision on application #" + id);
    }

    private static String mailpit(String path) throws Exception {
        URI uri = URI.create("http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(8025) + path);
        var request = HttpRequest.newBuilder(uri).GET().build();
        return HttpClient.newHttpClient().send(request, BodyHandlers.ofString()).body();
    }
}
