package com.localready.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import com.localready.TestcontainersConfiguration;
import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.assessment.port.RequirementChecker;
import com.localready.assessment.port.SupplierFactsProvider;
import com.localready.assessment.port.SupplierFactsProvider.SupplierFacts;
import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.RequirementSpec;
import com.localready.evaluation.ResultSource;
import com.localready.evaluation.ResultStatus;
import com.localready.evaluation.RuleType;
import com.localready.evaluation.policy.Decision;
import com.localready.evaluation.policy.DecisionPolicy;
import com.localready.shared.audit.AuditLog;
import com.localready.shared.audit.AuditService;

import jakarta.persistence.EntityManager;

/**
 * Full workflow against a real PostgreSQL (Testcontainers) with the V5 migration.
 * Other modules are replaced by mocks; everything of the assessment module is real.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class AssessmentPersistenceTest {

    @MockitoBean CriteriaVersionProvider criteria;
    @MockitoBean SupplierFactsProvider supplierFacts;
    @MockitoBean RequirementChecker checker;
    @MockitoBean DecisionPolicy decisionPolicy;

    @Autowired AssessmentService service;
    @Autowired AuditService audit;
    @Autowired EntityManager entityManager;

    private static final long REVIEWER = 7L;

    @Test
    void workflowSurvivesReloadWithOverrideSnapshotAndAuditTrail() {
        List<RequirementSpec> requirements = List.of(
                AssessmentFixtures.requirement(1, RuleType.DOCUMENT_VALID),
                AssessmentFixtures.requirement(2, RuleType.MANUAL_CHECK));
        DocumentSnapshot iso = new DocumentSnapshot(5L, "ISO_9001",
                LocalDate.of(2024, 8, 14), LocalDate.of(2027, 8, 14), "abc123");
        when(criteria.requirementsOf(anyLong())).thenReturn(requirements);
        when(criteria.ownerOrganizationOf(anyLong())).thenReturn(30L);
        when(criteria.isAvailableForNewApplication(anyLong())).thenReturn(true);
        when(supplierFacts.factsOf(anyLong())).thenReturn(new SupplierFacts(List.of(iso), 8));
        when(checker.check(any(), any())).thenReturn(
                RequirementResult.met("ISO 9001 geçerli, bitiş 14.08.2027"),
                RequirementResult.pendingReview("Referans projeler incelenecek"));
        when(decisionPolicy.decide(any())).thenReturn(new Decision(true, "UYGUN: tüm zorunlu kriterler karşılandı"));

        long id = service.apply(10L, 20L, 10L).id();
        service.submit(id, 10L);
        service.startReview(id, REVIEWER);
        service.runEvaluation(id, REVIEWER);
        service.overrideResult(id, 2L, RequirementResult.met("2 benzer proje doğrulandı"), REVIEWER);
        service.decide(id, REVIEWER);

        entityManager.flush();
        entityManager.clear();        // forget everything: the next read comes from the database

        Assessment reloaded = service.get(id);
        assertThat(reloaded.status()).isEqualTo(AssessmentStatus.QUALIFIED);
        assertThat(reloaded.buyerOrganizationId()).isEqualTo(30L);
        assertThat(reloaded.decisionSummary()).contains("UYGUN: tüm zorunlu kriterler karşılandı");
        assertThat(reloaded.documentSnapshot()).containsExactly(iso);

        AssessmentCriterion manual = reloaded.criteria().get(1);
        assertThat(manual.automatic().status()).isEqualTo(ResultStatus.PENDING_REVIEW);
        assertThat(manual.effective().status()).isEqualTo(ResultStatus.MET);
        assertThat(manual.effective().source()).isEqualTo(ResultSource.REVIEWER);
        assertThat(manual.overriddenBy()).contains(REVIEWER);
        assertThat(reloaded.effectiveResults()).extracting(CriterionResult::name)
                .containsExactly("Kriter 1", "Kriter 2");

        assertThat(audit.historyOf("ASSESSMENT", id)).extracting(AuditLog::action).containsExactly(
                "CREATED", "SUBMITTED", "REVIEW_STARTED", "EVALUATED", "RESULT_OVERRIDDEN", "DECIDED");
    }
}
