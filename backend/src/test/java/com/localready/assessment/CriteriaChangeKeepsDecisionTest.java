package com.localready.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.localready.TestcontainersConfiguration;
import com.localready.assessment.port.SupplierFactsProvider;
import com.localready.assessment.port.SupplierFactsProvider.SupplierFacts;
import com.localready.criteria.CriteriaQueryService;
import com.localready.criteria.CriteriaService;
import com.localready.criteria.RequirementInput;
import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.ResultStatus;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.UserRole;

/**
 * TC-18 with the real criteria module, rule engine, decision policy and PostgreSQL.
 * Only the supplier's documents are given by hand.
 */
@SpringBootTest(properties = "app.expiry-check.cron=-")
@Import(TestcontainersConfiguration.class)
class CriteriaChangeKeepsDecisionTest {

    private static final long BUYER_ORG = 7001L;
    private static final long SUPPLIER = 7101L;
    private static final long REVIEWER = 7201L;
    private static final CurrentUser BUYER = new CurrentUser(7301L, UserRole.BUYER, BUYER_ORG);

    @MockitoBean SupplierFactsProvider supplierFacts;

    @Autowired CriteriaService criteria;
    @Autowired CriteriaQueryService criteriaQueries;
    @Autowired AssessmentService assessments;
    @Autowired EvaluationRunner evaluationRunner;

    @Test
    @DisplayName("TC-18: a decision made with v1 stays as it was after v2 is published")
    void decisionOnV1SurvivesPublishingV2() {
        DocumentSnapshot iso9001 = new DocumentSnapshot(91L, "ISO_9001",
                LocalDate.of(2025, 1, 1), LocalDate.of(2099, 1, 1), "sha-iso-9001");
        when(supplierFacts.factsOf(anyLong())).thenReturn(new SupplierFacts(List.of(iso9001), 8));

        long setId = criteria.createSet(BUYER, "Welding subcontractors", "");
        long v1 = criteriaQueries.versions(BUYER, setId).getFirst().id();   // a new set starts with a draft
        criteria.addRequirement(BUYER, setId, v1, document("ISO 9001 certificate", "ISO_9001", 30));
        criteria.publish(BUYER, setId, v1);

        long id = assessments.apply(SUPPLIER, v1, SUPPLIER).id();
        assessments.submit(id, SUPPLIER);
        assessments.startReview(id, REVIEWER);
        assessments.runEvaluation(id, REVIEWER);
        assessments.decide(id, REVIEWER);

        long v2 = criteria.createDraft(BUYER, setId);
        criteria.addRequirement(BUYER, setId, v2, document("OHS certificate", "ISO_45001", 0));
        criteria.publish(BUYER, setId, v2);

        Assessment reloaded = assessments.get(id);
        assertThat(reloaded.status()).isEqualTo(AssessmentStatus.QUALIFIED);
        assertThat(reloaded.criteriaVersionId()).isEqualTo(v1);
        assertThat(assessments.versionLabelOf(v1).versionNumber()).isEqualTo(1);
        assertThat(reloaded.effectiveResults()).extracting(CriterionResult::name, CriterionResult::status)
                .containsExactly(tuple("ISO 9001 certificate", ResultStatus.MET));
        assertThat(reloaded.documentSnapshot()).containsExactly(iso9001);

        // The same supplier against v2 would not qualify: the old decision did not follow the change.
        assertThat(evaluationRunner.evaluate(SUPPLIER, v2).results())
                .extracting(CriterionResult::name, CriterionResult::status)
                .contains(tuple("OHS certificate", ResultStatus.MISSING));
    }

    private static RequirementInput document(String name, String type, int minRemainingDays) {
        return new RequirementInput(name, "", RuleType.DOCUMENT_VALID,
                RuleParams.of(Map.of("documentTypes", List.of(type), "minRemainingDays", minRemainingDays)), true, 1);
    }
}
