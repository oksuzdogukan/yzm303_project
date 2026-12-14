package com.localready.assessment;

import static com.localready.assessment.AssessmentFixtures.NOW;
import static com.localready.assessment.AssessmentFixtures.evaluated;
import static com.localready.assessment.AssessmentFixtures.inStatus;
import static com.localready.assessment.AssessmentFixtures.met;
import static com.localready.assessment.AssessmentFixtures.pending;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.localready.evaluation.DocumentFact;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.ResultSource;
import com.localready.evaluation.ResultStatus;

class AssessmentReviewTest {

    private static final long REVIEWER = 7L;

    @Test
    void overrideKeepsTheAutomaticResult() {
        Assessment assessment = evaluated();

        assessment.overrideResult(1L, RequirementResult.notMet("Belgedeki firma adı farklı", "Doğru belgeyi yükleyin"),
                REVIEWER, NOW);

        AssessmentCriterion row = assessment.criteria().getFirst();
        assertThat(row.automatic().status()).isEqualTo(ResultStatus.MET);
        assertThat(row.effective().status()).isEqualTo(ResultStatus.NOT_MET);
        assertThat(row.source()).isEqualTo(ResultSource.REVIEWER);
        assertThat(row.overriddenBy()).contains(REVIEWER);
        assertThat(row.overriddenAt()).contains(NOW);
        assertThat(assessment.effectiveResults().getFirst().status()).isEqualTo(ResultStatus.NOT_MET);
    }

    @Test
    void reviewerCannotOverrideWithPendingReview() {
        Assessment assessment = evaluated();

        assertThatThrownBy(() -> assessment.overrideResult(1L, RequirementResult.pendingReview("Sonra bakarım"),
                REVIEWER, NOW)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void overrideOfUnknownCriterionIsRejected() {
        Assessment assessment = evaluated();

        assertThatThrownBy(() -> assessment.overrideResult(99L, RequirementResult.met("Tamam"), REVIEWER, NOW))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("99");
    }

    @Test
    void cannotDecideBeforeEvaluation() {
        Assessment assessment = inStatus(AssessmentStatus.IN_REVIEW);

        assertThatThrownBy(() -> assessment.decide(true, "Uygun", NOW)).isInstanceOf(IllegalStateException.class);
        assertThat(assessment.status()).isEqualTo(AssessmentStatus.IN_REVIEW);
    }

    @Test
    void cannotDecideWhileManualCriterionIsPending() {
        Assessment assessment = inStatus(AssessmentStatus.IN_REVIEW);
        assessment.recordEvaluation(List.of(met(1), pending(2)), List.of(), NOW);

        assertThatThrownBy(() -> assessment.decide(true, "Uygun", NOW))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("1 criteria");

        assessment.overrideResult(2L, RequirementResult.met("2 benzer proje doğrulandı"), REVIEWER, NOW);
        assessment.decide(true, "Tüm zorunlu kriterler karşılandı", NOW);
        assertThat(assessment.status()).isEqualTo(AssessmentStatus.QUALIFIED);
    }

    @Test
    void resultsAreFrozenAfterDecision() {
        Assessment assessment = evaluated();
        assessment.decide(true, "Uygun", NOW);

        assertThatThrownBy(() -> assessment.overrideResult(1L, RequirementResult.met("x"), REVIEWER, NOW))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> assessment.recordEvaluation(List.of(), List.of(), NOW))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void resubmitAndReopenForceANewEvaluation() {
        Assessment changed = inStatus(AssessmentStatus.IN_REVIEW);
        changed.recordEvaluation(List.of(met(1)), List.of(), NOW);
        changed.requestChanges("Eksik belge");
        changed.resubmit();
        changed.startReview();
        assertThatThrownBy(() -> changed.decide(true, "Uygun", NOW)).isInstanceOf(IllegalStateException.class);

        Assessment suspended = inStatus(AssessmentStatus.SUSPENDED);
        suspended.reopenReview();
        assertThat(suspended.evaluatedAt()).isEmpty();
    }

    @Test
    void snapshotIsACopyThatOutsideChangesCannotTouch() {
        Assessment assessment = inStatus(AssessmentStatus.IN_REVIEW);
        DocumentFact iso = new DocumentFact(5L, "ISO_9001", LocalDate.of(2024, 8, 14), LocalDate.of(2027, 8, 14));
        List<DocumentSnapshot> docs = new ArrayList<>(List.of(DocumentSnapshot.of(iso, "abc123")));

        assessment.recordEvaluation(List.of(met(1)), docs, NOW);
        docs.clear();

        assertThat(assessment.documentSnapshot()).singleElement()
                .satisfies(s -> {
                    assertThat(s.sha256()).isEqualTo("abc123");
                    assertThat(s.toFact()).isEqualTo(iso);
                });
        assertThatThrownBy(() -> assessment.documentSnapshot().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
