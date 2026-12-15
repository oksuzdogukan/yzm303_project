package com.localready.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.jayway.jsonpath.JsonPath;
import com.localready.TestcontainersConfiguration;
import com.localready.assessment.Assessment;
import com.localready.assessment.port.AssessmentNotifier;

/** Assessment events with a real database and a real mail server (Mailpit). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Import(TestcontainersConfiguration.class)
@Testcontainers
class NotificationFlowTest {

    private static final String SUPPLIER = "SUPPLIER:1:10";
    private static final String OTHER_SUPPLIER = "SUPPLIER:2:11";
    private static final String REVIEWER = "REVIEWER:5:30";

    @Container
    static final GenericContainer<?> MAILPIT =
            new GenericContainer<>("axllent/mailpit:latest").withExposedPorts(1025, 8025);

    @DynamicPropertySource
    static void mail(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.host", MAILPIT::getHost);
        registry.add("spring.mail.port", () -> MAILPIT.getMappedPort(1025));
    }

    @Autowired MockMvc mvc;
    @Autowired AssessmentNotifier notifier;
    @Autowired TransactionTemplate transaction;
    @Autowired JdbcTemplate jdbc;

    private Assessment assessment;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.update("delete from notification");
        mailpit("DELETE", "/api/v1/messages");
        assessment = Assessment.draft(10L, 30L, 20L);
        ReflectionTestUtils.setField(assessment, "id", 5L);
        assessment.submit();
        assessment.startReview();
        assessment.requestChanges("ISO 45001 yükleyin");
    }

    @Test
    void supplierGetsAMailAndAnInAppNotification() throws Exception {
        transaction.executeWithoutResult(status -> notifier.changesRequested(assessment));

        String mails = mailpit("GET", "/api/v1/messages");
        assertThat(JsonPath.<List<String>>read(mails, "$.messages[*].To[*].Address"))
                .containsExactly("user1@demo.localready");
        String mailId = JsonPath.read(mails, "$.messages[0].ID");
        assertThat(JsonPath.<String>read(mailpit("GET", "/api/v1/message/" + mailId), "$.HTML"))
                .contains("ISO 45001 yükleyin");

        mvc.perform(get("/api/notifications").header("X-Dev-User", SUPPLIER))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].subject").value("Changes requested for application #5"))
                .andExpect(jsonPath("$[0].body").value("ISO 45001 yükleyin"))
                .andExpect(jsonPath("$[0].link").value("/assessments/5"))
                .andExpect(jsonPath("$[0].read").value(false));
        mvc.perform(get("/api/notifications").header("X-Dev-User", REVIEWER))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void suspensionTellsBothSides() throws Exception {
        ReflectionTestUtils.setField(assessment, "suspendReason", "ISO 9001 expired");

        transaction.executeWithoutResult(status -> notifier.suspended(assessment));

        assertThat(JsonPath.<List<String>>read(mailpit("GET", "/api/v1/messages"), "$.messages[*].To[*].Address"))
                .containsExactlyInAnyOrder("user1@demo.localready", "user4@demo.localready", "user5@demo.localready");
        assertThat(jdbc.queryForList("select user_id from notification", Long.class))
                .containsExactlyInAnyOrder(1L, 4L, 5L);
    }

    @Test
    void nothingIsSentWhenTheAssessmentIsRolledBack() throws Exception {
        transaction.executeWithoutResult(status -> {
            notifier.changesRequested(assessment);
            status.setRollbackOnly();
        });

        assertThat(JsonPath.<List<Object>>read(mailpit("GET", "/api/v1/messages"), "$.messages")).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from notification", Long.class)).isZero();
    }

    @Test
    void onlyTheOwnerMarksAsRead() throws Exception {
        transaction.executeWithoutResult(status -> notifier.changesRequested(assessment));
        long id = jdbc.queryForObject("select id from notification", Long.class);
        String url = "/api/notifications/" + id + "/read";

        mvc.perform(post(url).header("X-Dev-User", OTHER_SUPPLIER)).andExpect(status().isForbidden());
        mvc.perform(post(url)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/notifications/999999/read").header("X-Dev-User", SUPPLIER))
                .andExpect(status().isNotFound());
        mvc.perform(post(url).header("X-Dev-User", SUPPLIER)).andExpect(status().isNoContent());

        mvc.perform(get("/api/notifications").header("X-Dev-User", SUPPLIER))
                .andExpect(jsonPath("$[0].read").value(true));
    }

    private static String mailpit(String method, String path) throws Exception {
        URI uri = URI.create("http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(8025) + path);
        var request = HttpRequest.newBuilder(uri).method(method, HttpRequest.BodyPublishers.noBody()).build();
        return HttpClient.newHttpClient().send(request, BodyHandlers.ofString()).body();
    }
}
