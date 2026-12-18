package com.localready.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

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
import com.localready.document.expiry.ExpiryCheckJob;
import com.localready.document.storage.StoredFile;
import com.localready.document.validation.FileType;
import com.localready.document.validation.Upload;
import com.localready.evaluation.RequirementSpec;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.organization.Organization;
import com.localready.organization.OrganizationRepository;
import com.localready.organization.OrganizationType;
import com.localready.organization.Role;
import com.localready.organization.User;
import com.localready.organization.UserRepository;

/**
 * The daily expiry job with real modules: documents, users, rule engine, assessment, notifications,
 * PostgreSQL and a real mail server (Mailpit). Only the criteria versions are a mock.
 * "Today" is passed to the job, so the test moves time forward without touching the clock.
 */
@SpringBootTest(properties = "app.expiry-check.cron=-")
@Import(TestcontainersConfiguration.class)
@Testcontainers
class ExpiryCheckJobTest {

    private static final byte[] PDF = "%PDF-1.7".getBytes(StandardCharsets.US_ASCII);
    private static final AtomicInteger COMPANIES = new AtomicInteger();

    @Container
    static final GenericContainer<?> MAILPIT =
            new GenericContainer<>("axllent/mailpit:latest").withExposedPorts(1025, 8025);

    @DynamicPropertySource
    static void mail(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.host", MAILPIT::getHost);
        registry.add("spring.mail.port", () -> MAILPIT.getMappedPort(1025));
    }

    @MockitoBean CriteriaVersionProvider criteria;

    @Autowired ExpiryCheckJob job;
    @Autowired AssessmentService assessments;
    @Autowired DocumentRepository documents;
    @Autowired OrganizationRepository organizations;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate jdbc;
    @Autowired Clock clock;

    record Requirement(Long id, String name, RuleType ruleType, RuleParams params, boolean mandatory, int weight)
            implements RequirementSpec {
    }

    /** A new company with one user; returns {organizationId, userId}. */
    private long[] company(OrganizationType type, Role role, String email) {
        Organization organization = organizations.save(new Organization("Company " + email, type));
        User user = users.save(new User(email, "hash", "User " + email, role, organization));
        return new long[] {organization.getId(), user.getId()};
    }

    private static String email(String name) {
        return name + COMPANIES.incrementAndGet() + "@expiry.test";
    }

    private Document upload(long supplierId, String type, LocalDate expiry) {
        Upload upload = new Upload(type, expiry.minusYears(3), expiry, type + ".pdf", PDF);
        StoredFile file = new StoredFile("expiry-" + supplierId + "-" + type + "-" + expiry, "sha-" + expiry);
        return documents.save(new Document(supplierId, upload, FileType.PDF, file, 1L, clock.instant()));
    }

    private List<String> inAppSubjects(long userId) {
        return jdbc.queryForList("select subject from notification where user_id = ? order by id", String.class, userId);
    }

    @Test
    @DisplayName("TC-19 one reminder per threshold, even if the job runs twice a day")
    void reminderIsSentOncePerThreshold() throws Exception {
        LocalDate today = LocalDate.now(clock);
        String mail = email("supplier");
        long[] supplier = company(OrganizationType.SUPPLIER, Role.SUPPLIER, mail);
        upload(supplier[0], "ISO_45001", today.plusDays(7));                  // replaced below: no reminder
        Document iso = upload(supplier[0], "ISO_9001", today.plusDays(7));
        upload(supplier[0], "ISO_45001", today.plusYears(2));

        job.run(today);
        job.run(today);

        assertThat(inAppSubjects(supplier[1])).containsExactly("Document expires in 7 days: ISO_9001");
        assertThat(mailsTo(mail)).isEqualTo(1);
        assertThat(jdbc.queryForList("select threshold_days from expiry_reminder where document_id = ?",
                Integer.class, iso.id())).containsExactly(7);

        job.run(today.plusDays(6));                                            // 1 day left: next threshold

        assertThat(inAppSubjects(supplier[1])).containsExactly(
                "Document expires in 7 days: ISO_9001", "Document expires in 1 day: ISO_9001");
        assertThat(mailsTo(mail)).isEqualTo(2);
    }

    @Test
    @DisplayName("TC-20 an expired mandatory document suspends the qualification and both sides are told")
    void expiredMandatoryDocumentSuspends() throws Exception {
        LocalDate today = LocalDate.now(clock);
        String supplierMail = email("supplier");
        String buyerMail = email("buyer");
        long[] supplier = company(OrganizationType.SUPPLIER, Role.SUPPLIER, supplierMail);
        long[] buyer = company(OrganizationType.BUYER, Role.BUYER, buyerMail);
        LocalDate expiry = today.plusDays(40);
        upload(supplier[0], "ISO_9001", expiry);
        RuleParams iso = RuleParams.of(Map.of("documentTypes", List.of("ISO_9001"), "minRemainingDays", 0));
        when(criteria.requirementsOf(anyLong())).thenReturn(List.of(
                new Requirement(1L, "ISO 9001 must be valid", RuleType.DOCUMENT_VALID, iso, true, 1)));
        when(criteria.ownerOrganizationOf(anyLong())).thenReturn(buyer[0]);
        when(criteria.isAvailableForNewApplication(anyLong())).thenReturn(true);

        long id = assessments.apply(supplier[0], 20L, supplier[1]).id();
        assessments.submit(id, supplier[1]);
        assessments.startReview(id, buyer[1]);
        assessments.runEvaluation(id, buyer[1]);                             // real rule engine: ISO 9001 is valid
        assertThat(assessments.decide(id, buyer[1]).status()).isEqualTo(AssessmentStatus.QUALIFIED);

        job.run(expiry);                                                     // valid on its expiry day
        assertThat(assessments.get(id).status()).isEqualTo(AssessmentStatus.QUALIFIED);

        job.run(expiry.plusDays(1));
        job.run(expiry.plusDays(1));

        Assessment suspended = assessments.get(id);
        assertThat(suspended.status()).isEqualTo(AssessmentStatus.SUSPENDED);
        assertThat(suspended.suspendReason()).hasValueSatisfying(reason -> assertThat(reason)
                .startsWith("Mandatory document expired: ISO_9001"));
        String subject = "Qualification suspended: application #" + id;
        assertThat(inAppSubjects(supplier[1])).containsOnlyOnce(subject);
        assertThat(inAppSubjects(buyer[1])).containsExactly(subject);
        assertThat(mailsTo(buyerMail)).isEqualTo(1);
        assertThat(mailsTo(supplierMail)).isGreaterThanOrEqualTo(1);       // plus the expiry reminders
    }

    private static long mailsTo(String address) throws Exception {
        URI uri = URI.create("http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(8025)
                + "/api/v1/messages?limit=500");
        var request = HttpRequest.newBuilder(uri).GET().build();
        String body = HttpClient.newHttpClient().send(request, BodyHandlers.ofString()).body();
        return JsonPath.<List<String>>read(body, "$.messages[*].To[*].Address").stream()
                .filter(address::equals)
                .count();
    }
}
