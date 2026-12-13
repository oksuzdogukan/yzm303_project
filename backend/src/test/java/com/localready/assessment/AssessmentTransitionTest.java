package com.localready.assessment;

import static com.localready.assessment.AssessmentFixtures.NOW;
import static com.localready.assessment.AssessmentFixtures.inStatus;
import static com.localready.assessment.AssessmentFixtures.met;
import static com.localready.assessment.AssessmentStatus.CHANGES_REQUESTED;
import static com.localready.assessment.AssessmentStatus.DRAFT;
import static com.localready.assessment.AssessmentStatus.IN_REVIEW;
import static com.localready.assessment.AssessmentStatus.NOT_QUALIFIED;
import static com.localready.assessment.AssessmentStatus.QUALIFIED;
import static com.localready.assessment.AssessmentStatus.SUBMITTED;
import static com.localready.assessment.AssessmentStatus.SUSPENDED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AssessmentTransitionTest {

    /** Every action and the only statuses it may start from (Figure 5). */
    private static final Map<String, Set<AssessmentStatus>> ALLOWED_FROM = Map.of(
            "submit", EnumSet.of(DRAFT),
            "resubmit", EnumSet.of(CHANGES_REQUESTED),
            "startReview", EnumSet.of(SUBMITTED),
            "requestChanges", EnumSet.of(IN_REVIEW),
            "decide", EnumSet.of(IN_REVIEW),
            "suspend", EnumSet.of(QUALIFIED),
            "reopenReview", EnumSet.of(SUSPENDED));

    private static final Map<String, Consumer<Assessment>> ACTIONS = Map.of(
            "submit", Assessment::submit,
            "resubmit", Assessment::resubmit,
            "startReview", Assessment::startReview,
            "requestChanges", a -> a.requestChanges("Eksik belge"),
            "decide", a -> {
                if (a.status() == IN_REVIEW) {
                    a.recordEvaluation(List.of(met(1)), List.of(), NOW);
                }
                a.decide(true, "Uygun", NOW);
            },
            "suspend", a -> a.suspend("Belge doldu"),
            "reopenReview", Assessment::reopenReview);

    static Stream<Arguments> everyStatusAndAction() {
        List<Arguments> cases = new ArrayList<>();
        for (AssessmentStatus status : AssessmentStatus.values()) {
            for (String action : ACTIONS.keySet()) {
                cases.add(Arguments.of(status, action, ALLOWED_FROM.get(action).contains(status)));
            }
        }
        return cases.stream();
    }

    @ParameterizedTest(name = "{1} from {0} allowed={2}")
    @MethodSource("everyStatusAndAction")
    void onlyTransitionsInTheDiagramAreAllowed(AssessmentStatus from, String action, boolean allowed) {
        Assessment assessment = inStatus(from);

        if (allowed) {
            ACTIONS.get(action).accept(assessment);
            assertThat(assessment.status()).isNotEqualTo(from);
        } else {
            assertThatThrownBy(() -> ACTIONS.get(action).accept(assessment))
                    .isInstanceOf(IllegalStateTransitionException.class);
            assertThat(assessment.status()).isEqualTo(from);   // failed action changes nothing
        }
    }

    @Test
    void tc12_decideOnDraftIsRejected() {
        Assessment draft = inStatus(DRAFT);

        assertThatThrownBy(() -> draft.decide(true, "Uygun", NOW))
                .isInstanceOf(IllegalStateTransitionException.class)
                .hasMessageContaining("DRAFT");
    }

    @Test
    void tc13_requestChangesThenResubmit() {
        Assessment assessment = inStatus(IN_REVIEW);

        assessment.requestChanges("ISO 45001 yükleyin");
        assertThat(assessment.status()).isEqualTo(CHANGES_REQUESTED);
        assertThat(assessment.changeRequestNote()).contains("ISO 45001 yükleyin");

        assessment.resubmit();
        assertThat(assessment.status()).isEqualTo(SUBMITTED);
    }

    @Test
    void happyPathToQualifiedThenSuspendedThenReviewedAgain() {
        Assessment assessment = AssessmentFixtures.evaluated();

        assessment.decide(true, "Tüm zorunlu kriterler karşılandı", NOW);
        assertThat(assessment.status()).isEqualTo(QUALIFIED);
        assertThat(assessment.qualified()).contains(true);

        assessment.suspend("ISO 9001 süresi doldu");
        assertThat(assessment.status()).isEqualTo(SUSPENDED);
        assertThat(assessment.suspendReason()).contains("ISO 9001 süresi doldu");

        assessment.reopenReview();
        assertThat(assessment.status()).isEqualTo(IN_REVIEW);
        assertThat(assessment.suspendReason()).isEmpty();
    }

    @Test
    void notQualifiedIsFinal() {
        Assessment assessment = inStatus(NOT_QUALIFIED);

        for (Consumer<Assessment> action : ACTIONS.values()) {
            assertThatThrownBy(() -> action.accept(assessment)).isInstanceOf(IllegalStateTransitionException.class);
        }
    }

    @Test
    void blankNotesAreRejectedWithoutChangingStatus() {
        Assessment inReview = inStatus(IN_REVIEW);
        assertThatThrownBy(() -> inReview.requestChanges(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThat(inReview.status()).isEqualTo(IN_REVIEW);

        Assessment qualified = inStatus(QUALIFIED);
        assertThatThrownBy(() -> qualified.suspend("")).isInstanceOf(IllegalArgumentException.class);
        assertThat(qualified.status()).isEqualTo(QUALIFIED);
    }
}
