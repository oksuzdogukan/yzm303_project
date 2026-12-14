package com.localready.assessment;

import java.time.Instant;
import java.util.List;

import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.evaluation.TestRequirement;

/** Builds assessments in a given status by walking the real transitions, never by setting a field. */
final class AssessmentFixtures {

    static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");

    private AssessmentFixtures() {
    }

    static CriterionResult met(long requirementId) {
        return CriterionResult.automatic(requirement(requirementId, RuleType.DOCUMENT_VALID),
                RequirementResult.met("ISO 9001 geçerli, bitiş 14.08.2027"));
    }

    static CriterionResult pending(long requirementId) {
        return CriterionResult.automatic(requirement(requirementId, RuleType.MANUAL_CHECK),
                RequirementResult.pendingReview("Referans projeler değerlendirici tarafından incelenecek"));
    }

    static TestRequirement requirement(long id, RuleType type) {
        return new TestRequirement(id, "Kriter " + id, type, RuleParams.empty(), true, 1);
    }

    /** IN_REVIEW with one met criterion, ready to decide. */
    static Assessment evaluated() {
        Assessment a = inStatus(AssessmentStatus.IN_REVIEW);
        a.recordEvaluation(List.of(met(1)), List.of(), NOW);
        return a;
    }

    static Assessment inStatus(AssessmentStatus target) {
        Assessment a = Assessment.draft(10L, 30L, 20L);
        switch (target) {
            case DRAFT -> { }
            case SUBMITTED -> a.submit();
            case IN_REVIEW -> {
                a.submit();
                a.startReview();
            }
            case CHANGES_REQUESTED -> {
                a.submit();
                a.startReview();
                a.requestChanges("ISO 45001 yükleyin");
            }
            case QUALIFIED, NOT_QUALIFIED -> {
                a.submit();
                a.startReview();
                a.recordEvaluation(List.of(met(1)), List.of(), NOW);
                a.decide(target == AssessmentStatus.QUALIFIED, "Karar", NOW);
            }
            case SUSPENDED -> {
                a = inStatus(AssessmentStatus.QUALIFIED);
                a.suspend("ISO 9001 süresi doldu");
            }
        }
        return a;
    }
}
