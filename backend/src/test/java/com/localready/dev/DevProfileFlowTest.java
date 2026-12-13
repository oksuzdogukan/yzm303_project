package com.localready.dev;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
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
 * Also guards the dev fakes, which the frontend relies on until the real modules are merged.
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

    @Test
    void demoScenarioEndToEnd() throws Exception {
        String created = mvc.perform(post("/api/assessments").header("X-Dev-User", SUPPLIER)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"criteriaVersionId\": 20}"))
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

        mvc.perform(post(base + "/criteria/4/override").header("X-Dev-User", REVIEWER)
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
                        .content("{\"criteriaVersionId\": 20, \"supplierIds\": [11, 12]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suppliers[0].source").value("PREVIEW"))
                .andExpect(jsonPath("$.suppliers[0].allMandatoryMet").value(false))
                .andExpect(jsonPath("$.rows[1].cells[0].status").value("NOT_MET"));   // Demir's OHSAS expired
    }

    @Test
    void missingOrBrokenHeaderIsUnauthorized() throws Exception {
        mvc.perform(get("/api/assessments")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/assessments").header("X-Dev-User", "KING:1:1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/dev/users")).andExpect(jsonPath("$.length()").value(6));
    }
}
