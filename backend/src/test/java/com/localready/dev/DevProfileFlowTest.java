package com.localready.dev;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import com.localready.criteria.CriteriaService;
import com.localready.criteria.RequirementInput;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.UserRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.localready.TestcontainersConfiguration;

/**
 * The demo scenario over HTTP with the dev profile and a real database:
 * supplier applies and submits, reviewer evaluates, accepts the manual criterion, decides.
 * Uses real persisted criteria and evaluators with the remaining dev supplier and decision fakes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Import(TestcontainersConfiguration.class)
class DevProfileFlowTest {

    private static final String SUPPLIER = "SUPPLIER:1:10";
    private static final String OTHER_SUPPLIER = "SUPPLIER:2:11";
    private static final String REVIEWER = "REVIEWER:5:30";

    @Autowired MockMvc mvc;
    @Autowired CriteriaService criteriaService;
    @Autowired JdbcTemplate jdbc;
    private long versionId;
    private long manualId;

    @BeforeEach
    void createPublishedCriteria() {
        var buyer = new CurrentUser(4L, UserRole.BUYER, 30L);
        long setId = criteriaService.createSet(buyer, "Integration test criteria", "");
        versionId = jdbc.queryForObject(
                "select id from criteria_set_versions where criteria_set_id = ?", Long.class, setId);
        add(buyer, setId, "Valid ISO 9001", RuleType.DOCUMENT_VALID,
                Map.of("documentTypes", List.of("ISO_9001"), "minRemainingDays", 30), true, 3);
        add(buyer, setId, "OHS certificate", RuleType.DOCUMENT_VALID,
                Map.of("documentTypes", List.of("ISO_45001", "OHSAS_18001"), "minRemainingDays", 0), true, 3);
        add(buyer, setId, "Experience", RuleType.MIN_EXPERIENCE_YEARS, Map.of("years", 5), true, 2);
        manualId = add(buyer, setId, "Reference projects", RuleType.MANUAL_CHECK,
                Map.of("guidance", "Check the reference project documents"), true, 2);
        add(buyer, setId, "ISO 14001", RuleType.DOCUMENT_VALID,
                Map.of("documentTypes", List.of("ISO_14001"), "minRemainingDays", 0), false, 1);
        criteriaService.publish(buyer, setId, versionId);
    }

    private long add(CurrentUser buyer, long setId, String name, RuleType type,
                     Map<String, ?> params, boolean mandatory, int weight) {
        return criteriaService.addRequirement(buyer, setId, versionId,
                new RequirementInput(name, "", type, RuleParams.of(params), mandatory, weight));
    }

    @Test
    void demoScenarioEndToEnd() throws Exception {
        String created = mvc.perform(post("/api/assessments").header("X-Dev-User", SUPPLIER)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"criteriaVersionId\": " + versionId + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");
        String base = "/api/assessments/" + id;

        mvc.perform(post(base + "/submit").header("X-Dev-User", SUPPLIER)).andExpect(status().isOk());
        mvc.perform(get(base).header("X-Dev-User", OTHER_SUPPLIER)).andExpect(status().isForbidden());
        mvc.perform(post(base + "/start-review").header("X-Dev-User", REVIEWER)).andExpect(status().isOk());

        mvc.perform(post(base + "/evaluate").header("X-Dev-User", REVIEWER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.criteria.length()").value(5))
                .andExpect(jsonPath("$.criteria[0].status").value("MET"))
                .andExpect(jsonPath("$.criteria[3].status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.criteria[4].status").value("MISSING"))
                .andExpect(jsonPath("$.documents.length()").value(2));

        mvc.perform(post(base + "/decide").header("X-Dev-User", REVIEWER))
                .andExpect(status().isConflict());     // manual criterion still pending

        mvc.perform(post(base + "/criteria/" + manualId + "/override").header("X-Dev-User", REVIEWER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"MET\", \"reason\": \"2 similar projects verified\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.criteria[3].source").value("REVIEWER"));

        mvc.perform(post(base + "/decide").header("X-Dev-User", REVIEWER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("QUALIFIED"))
                .andExpect(jsonPath("$.decisionSummary").value("QUALIFIED: all mandatory criteria met"));

        mvc.perform(get(base + "/history").header("X-Dev-User", REVIEWER))
                .andExpect(jsonPath("$.length()").value(6));
        mvc.perform(get("/api/suppliers/search").param("status", "QUALIFIED").header("X-Dev-User", REVIEWER))
                .andExpect(jsonPath("$[0].supplierId").value(10));
    }

    @Test
    void compareShowsPreviewForSuppliersWithoutAssessment() throws Exception {
        mvc.perform(post("/api/suppliers/compare").header("X-Dev-User", "BUYER:4:30")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"criteriaVersionId\": " + versionId + ", \"supplierIds\": [11, 12]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suppliers[0].source").value("PREVIEW"))
                .andExpect(jsonPath("$.suppliers[0].allMandatoryMet").value(false))
                .andExpect(jsonPath("$.rows[1].cells[0].status").value("NOT_MET"));   // Demir's OHSAS expired
    }

    @Test
    void demoCriteriaSetIsSeededAndOpenForSuppliers() throws Exception {
        String open = mvc.perform(get("/api/criteria-sets").param("open", "true").header("X-Dev-User", SUPPLIER))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> sets = JsonPath.read(open, "$[?(@.name == '" + DevCriteriaSeed.SET_NAME + "')]");
        assertThat(sets).hasSize(1);                       // seeded once, not on every start
        assertThat(sets.getFirst()).containsEntry("versionNumber", 1);

        long seededVersion = ((Number) sets.getFirst().get("latestPublishedVersionId")).longValue();
        mvc.perform(get("/api/criteria-sets").header("X-Dev-User", "BUYER:4:30"))
                .andExpect(jsonPath("$[0].name").value(DevCriteriaSeed.SET_NAME))
                .andExpect(jsonPath("$[0].latestPublishedVersionId").value(seededVersion));
    }

    @Test
    void missingOrBrokenHeaderIsUnauthorized() throws Exception {
        mvc.perform(get("/api/assessments")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/assessments").header("X-Dev-User", "KING:1:1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/dev/users")).andExpect(jsonPath("$.length()").value(6));
    }
}
