package com.localready.assessment.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.localready.assessment.Assessment;
import com.localready.assessment.AssessmentNotFoundException;
import com.localready.assessment.AssessmentService;
import com.localready.assessment.AssessmentStatus;
import com.localready.assessment.IllegalStateTransitionException;
import com.localready.assessment.port.CriteriaVersionProvider.VersionLabel;
import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.evaluation.TestRequirement;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.CurrentUserProvider;
import com.localready.shared.security.UnauthenticatedException;
import com.localready.shared.security.UserRole;

/** HTTP layer only: the service is mocked. Checks access rules, validation and error codes. */
@WebMvcTest(AssessmentController.class)
// Security filters off: this test checks the controller with a fake CurrentUserProvider.
// Login itself is tested in auth.JwtSecurityTest.
@AutoConfigureMockMvc(addFilters = false)
@Import(AssessmentAccess.class)
class AssessmentControllerTest {

    private static final long SUPPLIER_ORG = 10L;
    private static final long BUYER_ORG = 30L;
    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");

    private static final CurrentUser SUPPLIER = new CurrentUser(1L, UserRole.SUPPLIER, SUPPLIER_ORG);
    private static final CurrentUser OTHER_SUPPLIER = new CurrentUser(2L, UserRole.SUPPLIER, 11L);
    private static final CurrentUser REVIEWER = new CurrentUser(3L, UserRole.REVIEWER, BUYER_ORG);
    private static final CurrentUser OTHER_REVIEWER = new CurrentUser(4L, UserRole.REVIEWER, 31L);

    @Autowired MockMvc mvc;
    @MockitoBean AssessmentService service;
    @MockitoBean CurrentUserProvider users;

    private Assessment draft;

    @BeforeEach
    void setUp() {
        draft = withId(Assessment.draft(SUPPLIER_ORG, BUYER_ORG, 20L), 1L);
        when(service.get(1L)).thenReturn(draft);
        when(service.versionLabelOf(20L)).thenReturn(new VersionLabel("Welding subcontractor qualification", 1));
    }

    @Test
    void supplierAppliesForOwnCompany() throws Exception {
        when(users.current()).thenReturn(SUPPLIER);
        when(service.apply(SUPPLIER_ORG, 20L, 1L)).thenReturn(draft);

        mvc.perform(post("/api/assessments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"criteriaVersionId\": 20}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/assessments/1"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.criteriaVersionId").value(20))
                .andExpect(jsonPath("$.criteriaSetName").value("Welding subcontractor qualification"))
                .andExpect(jsonPath("$.criteriaVersionNumber").value(1));
    }

    @Test
    void reviewerCannotApply() throws Exception {
        when(users.current()).thenReturn(REVIEWER);

        mvc.perform(post("/api/assessments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"criteriaVersionId\": 20}"))
                .andExpect(status().isForbidden());
        verify(service, never()).apply(anyLong(), anyLong(), anyLong());
    }

    @Test
    void applyWithoutVersionIsBadRequest() throws Exception {
        when(users.current()).thenReturn(SUPPLIER);

        mvc.perform(post("/api/assessments").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.criteriaVersionId").exists());
    }

    @Test
    void otherSupplierCannotSeeOrSubmit() throws Exception {
        when(users.current()).thenReturn(OTHER_SUPPLIER);

        mvc.perform(get("/api/assessments/1")).andExpect(status().isForbidden());
        mvc.perform(post("/api/assessments/1/submit")).andExpect(status().isForbidden());
        verify(service, never()).submit(anyLong(), anyLong());
    }

    @Test
    void reviewerDecidesAndGetsExplainedResult() throws Exception {
        Assessment decided = evaluatedAndDecided();
        when(users.current()).thenReturn(REVIEWER);
        when(service.get(2L)).thenReturn(decided);
        when(service.decide(2L, 3L)).thenReturn(decided);

        mvc.perform(post("/api/assessments/2/decide"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("QUALIFIED"))
                .andExpect(jsonPath("$.decisionSummary").value("UYGUN"))
                .andExpect(jsonPath("$.criteria[0].status").value("MET"))
                .andExpect(jsonPath("$.criteria[0].reason").value("ISO 9001 geçerli"))
                .andExpect(jsonPath("$.criteria[0].source").value("AUTOMATIC"));
    }

    @Test
    void reviewerOfAnotherBuyerCannotDecide() throws Exception {
        when(users.current()).thenReturn(OTHER_REVIEWER);

        mvc.perform(post("/api/assessments/1/decide")).andExpect(status().isForbidden());
        verify(service, never()).decide(anyLong(), anyLong());
    }

    @Test
    void supplierCannotDoReviewerActions() throws Exception {
        when(users.current()).thenReturn(SUPPLIER);

        mvc.perform(post("/api/assessments/1/start-review")).andExpect(status().isForbidden());
        mvc.perform(post("/api/assessments/1/evaluate")).andExpect(status().isForbidden());
    }

    @Test
    void overrideNeedsAReason() throws Exception {
        when(users.current()).thenReturn(REVIEWER);

        mvc.perform(post("/api/assessments/1/criteria/5/override").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"MET\", \"reason\": \" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.reason").exists());
        verify(service, never()).overrideResult(anyLong(), anyLong(), any(), anyLong());
    }

    @Test
    void forbiddenTransitionIsConflict() throws Exception {
        when(users.current()).thenReturn(REVIEWER);
        when(service.decide(1L, 3L)).thenThrow(
                new IllegalStateTransitionException(AssessmentStatus.DRAFT, AssessmentStatus.QUALIFIED));

        mvc.perform(post("/api/assessments/1/decide"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Assessment cannot move from DRAFT to QUALIFIED"));
    }

    @Test
    void unknownAssessmentIsNotFound() throws Exception {
        when(users.current()).thenReturn(REVIEWER);
        when(service.get(99L)).thenThrow(new AssessmentNotFoundException(99L));

        mvc.perform(get("/api/assessments/99")).andExpect(status().isNotFound());
    }

    @Test
    void noLoginIsUnauthorized() throws Exception {
        when(users.current()).thenThrow(new UnauthenticatedException());

        mvc.perform(get("/api/assessments")).andExpect(status().isUnauthorized());
    }

    @Test
    void listDependsOnRole() throws Exception {
        when(service.ofSupplier(SUPPLIER_ORG)).thenReturn(List.of(draft));
        when(service.ofBuyer(BUYER_ORG)).thenReturn(List.of());

        when(users.current()).thenReturn(SUPPLIER);
        mvc.perform(get("/api/assessments"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].criteriaVersionNumber").value(1));   // the number, not the id 20

        when(users.current()).thenReturn(REVIEWER);
        mvc.perform(get("/api/assessments")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void supplierCannotSeeHistory() throws Exception {
        when(users.current()).thenReturn(SUPPLIER);

        mvc.perform(get("/api/assessments/1/history")).andExpect(status().isForbidden());
    }

    private static Assessment evaluatedAndDecided() {
        Assessment a = withId(Assessment.draft(SUPPLIER_ORG, BUYER_ORG, 20L), 2L);
        a.submit();
        a.startReview();
        var requirement = new TestRequirement(5L, "ISO 9001", RuleType.DOCUMENT_VALID, RuleParams.empty(), true, 1);
        a.recordEvaluation(List.of(CriterionResult.automatic(requirement, RequirementResult.met("ISO 9001 geçerli"))),
                List.of(), NOW);
        a.decide(true, "UYGUN", NOW);
        return a;
    }

    private static Assessment withId(Assessment a, long id) {
        ReflectionTestUtils.setField(a, "id", id);
        return a;
    }
}
