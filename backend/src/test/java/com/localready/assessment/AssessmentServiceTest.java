package com.localready.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.localready.assessment.port.AssessmentNotifier;
import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.assessment.port.CriteriaVersionProvider.VersionLabel;
import com.localready.assessment.port.RequirementChecker;
import com.localready.assessment.port.SupplierFactsProvider.SupplierFacts;
import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.RequirementSpec;
import com.localready.evaluation.ResultSource;
import com.localready.evaluation.ResultStatus;
import com.localready.evaluation.RuleType;
import com.localready.evaluation.policy.Decision;
import com.localready.shared.audit.AuditService;

/** AssessmentService with fake ports: no database, no Spring. */
class AssessmentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");
    private static final long SUPPLIER = 10L;
    private static final long VERSION = 20L;
    private static final long BUYER = 30L;
    private static final long REVIEWER = 7L;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final AssessmentRepository repository = mock(AssessmentRepository.class);
    private final AuditService audit = mock(AuditService.class);
    private final AssessmentNotifier notifier = mock(AssessmentNotifier.class);

    private final List<RequirementSpec> requirements = List.of(
            AssessmentFixtures.requirement(1, RuleType.DOCUMENT_VALID),
            AssessmentFixtures.requirement(2, RuleType.MANUAL_CHECK));
    private final DocumentSnapshot iso = new DocumentSnapshot(5L, "ISO_9001",
            LocalDate.of(2024, 8, 14), LocalDate.of(2027, 8, 14), "abc123");

    /** Records every context the fake checker saw, to assert what the engine was given. */
    private final List<EvaluationContext> seenContexts = new ArrayList<>();
    private final RequirementChecker checker = (requirement, context) -> {
        seenContexts.add(context);
        return requirement.ruleType() == RuleType.MANUAL_CHECK
                ? RequirementResult.pendingReview("Değerlendirici inceleyecek")
                : RequirementResult.met("ISO 9001 geçerli");
    };

    /** Records what the policy received; qualified if every result is MET. */
    private final List<List<CriterionResult>> policyInputs = new ArrayList<>();

    /** What the fake criteria module answers to isAvailableForNewApplication. */
    private boolean versionOpen = true;

    private AssessmentService service;
    private Assessment assessment;

    @BeforeEach
    void setUp() {
        CriteriaVersionProvider criteria = new CriteriaVersionProvider() {
            @Override
            public List<RequirementSpec> requirementsOf(long criteriaVersionId) {
                return requirements;
            }

            @Override
            public boolean isAvailableForNewApplication(long criteriaVersionId) {
                return versionOpen;
            }

            @Override
            public long ownerOrganizationOf(long criteriaVersionId) {
                return BUYER;
            }

            @Override
            public VersionLabel labelOf(long criteriaVersionId) {
                return new VersionLabel("Welding subcontractor qualification", 1);
            }
        };
        var runner = new EvaluationRunner(criteria, supplierId -> new SupplierFacts(List.of(iso), 8), checker, clock);
        service = new AssessmentService(repository, criteria, runner,
                results -> {
                    policyInputs.add(results);
                    boolean ok = results.stream().allMatch(r -> r.status() == ResultStatus.MET);
                    return new Decision(ok, ok ? "UYGUN" : "UYGUN DEĞİL");
                },
                audit, List.of(notifier), clock);

        assessment = Assessment.draft(SUPPLIER, BUYER, VERSION);
        ReflectionTestUtils.setField(assessment, "id", 1L);   // as if saved
        when(repository.findById(1L)).thenReturn(Optional.of(assessment));
    }

    @Test
    void applyCreatesDraftAndAudits() {
        when(repository.save(any())).thenReturn(assessment);

        Assessment created = service.apply(SUPPLIER, VERSION, SUPPLIER);

        assertThat(created.status()).isEqualTo(AssessmentStatus.DRAFT);
        verify(repository).save(argThat(a -> a.buyerOrganizationId() == BUYER));
        verify(audit).record("ASSESSMENT", 1L, "CREATED", SUPPLIER, "criteriaVersion=20");
    }

    @Test
    void applyTwiceToSameVersionIsRejected() {
        when(repository.existsBySupplierIdAndCriteriaVersionIdAndStatusNot(SUPPLIER, VERSION,
                AssessmentStatus.NOT_QUALIFIED)).thenReturn(true);

        assertThatThrownBy(() -> service.apply(SUPPLIER, VERSION, SUPPLIER))
                .isInstanceOf(IllegalStateException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void applyToVersionNotOpenForNewApplicationsIsRejected() {
        versionOpen = false;   // a newer version was published, or the set was archived

        assertThatThrownBy(() -> service.apply(SUPPLIER, VERSION, SUPPLIER))
                .isInstanceOf(AssessmentRuleException.class)
                .hasMessageContaining("not open for new applications");
        verify(repository, never()).save(any());
        verifyNoInteractions(audit);
    }

    @Test
    void existingAssessmentKeepsItsVersionAfterItClosesForNewApplications() {
        service.submit(1L, SUPPLIER);
        versionOpen = false;   // v2 is published while v1's application waits for review

        service.startReview(1L, REVIEWER);
        service.runEvaluation(1L, REVIEWER);

        assertThat(assessment.criteriaVersionId()).isEqualTo(VERSION);
        assertThat(assessment.criteria()).hasSize(2);
    }

    @Test
    void runEvaluationChecksEveryCriterionWithSupplierFactsAndStoresSnapshot() {
        service.submit(1L, SUPPLIER);
        service.startReview(1L, REVIEWER);

        service.runEvaluation(1L, REVIEWER);

        assertThat(seenContexts).hasSize(2);
        EvaluationContext ctx = seenContexts.getFirst();
        assertThat(ctx.today()).isEqualTo(LocalDate.of(2026, 12, 13));       // from the injected clock
        assertThat(ctx.experienceYears()).hasValue(8);
        assertThat(ctx.documents()).containsExactly(iso.toFact());

        assertThat(assessment.effectiveResults()).extracting(CriterionResult::status)
                .containsExactly(ResultStatus.MET, ResultStatus.PENDING_REVIEW);
        assertThat(assessment.documentSnapshot()).containsExactly(iso);
        assertThat(assessment.evaluatedAt()).contains(NOW);
        verify(audit).record("ASSESSMENT", 1L, "EVALUATED", REVIEWER, "2 criteria evaluated");
    }

    @Test
    void decideUsesReviewerOverridesAndNotifies() {
        service.submit(1L, SUPPLIER);
        service.startReview(1L, REVIEWER);
        service.runEvaluation(1L, REVIEWER);
        service.overrideResult(1L, 2L, RequirementResult.met("2 benzer proje doğrulandı"), REVIEWER);

        service.decide(1L, REVIEWER);

        assertThat(policyInputs.getFirst()).extracting(CriterionResult::source)
                .containsExactly(ResultSource.AUTOMATIC, ResultSource.REVIEWER);
        assertThat(assessment.status()).isEqualTo(AssessmentStatus.QUALIFIED);
        assertThat(assessment.decisionSummary()).contains("UYGUN");
        verify(audit).record(eq("ASSESSMENT"), eq(1L), eq("RESULT_OVERRIDDEN"), eq(REVIEWER), anyString());
        verify(audit).record("ASSESSMENT", 1L, "DECIDED", REVIEWER, "UYGUN");
        verify(notifier).decided(assessment);
    }

    @Test
    void decideChecksTheAssessmentBeforeAskingThePolicy() {
        service.submit(1L, SUPPLIER);
        service.startReview(1L, REVIEWER);
        assertThatThrownBy(() -> service.decide(1L, REVIEWER))
                .isInstanceOf(AssessmentRuleException.class)
                .hasMessageContaining("Run the evaluation");

        service.runEvaluation(1L, REVIEWER);   // the manual criterion is now PENDING_REVIEW
        assertThatThrownBy(() -> service.decide(1L, REVIEWER))
                .isInstanceOf(AssessmentRuleException.class)
                .hasMessageContaining("1 criteria still wait for the reviewer");

        assertThat(policyInputs).isEmpty();
        assertThat(assessment.status()).isEqualTo(AssessmentStatus.IN_REVIEW);
    }

    @Test
    void requestChangesAndSuspendNotify() {
        service.submit(1L, SUPPLIER);
        service.startReview(1L, REVIEWER);
        service.requestChanges(1L, "ISO 45001 yükleyin", REVIEWER);
        verify(notifier).changesRequested(assessment);

        Assessment qualified = AssessmentFixtures.inStatus(AssessmentStatus.QUALIFIED);
        ReflectionTestUtils.setField(qualified, "id", 2L);
        when(repository.findById(2L)).thenReturn(Optional.of(qualified));

        service.suspend(2L, "ISO 9001 süresi doldu", null);

        assertThat(qualified.status()).isEqualTo(AssessmentStatus.SUSPENDED);
        verify(audit).record(eq("ASSESSMENT"), eq(2L), eq("SUSPENDED"), isNull(), eq("ISO 9001 süresi doldu"));
        verify(notifier).suspended(qualified);
    }

    @Test
    void rejectedActionWritesNoAuditAndSendsNothing() {
        assertThatThrownBy(() -> service.decide(1L, REVIEWER))
                .isInstanceOf(IllegalStateTransitionException.class);

        verify(audit, never()).record(anyString(), anyLong(), anyString(), any(), any());
        verify(notifier, never()).decided(any());
    }

    @Test
    void unknownAssessmentIsNotFound() {
        assertThatThrownBy(() -> service.get(99L)).isInstanceOf(AssessmentNotFoundException.class);
    }
}
