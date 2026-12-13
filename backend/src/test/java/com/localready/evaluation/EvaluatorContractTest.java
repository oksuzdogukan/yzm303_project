package com.localready.evaluation;

import static com.localready.evaluation.TestRequirement.clockAt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.localready.evaluation.creator.DocumentValidCreator;
import com.localready.evaluation.creator.ManualCheckCreator;
import com.localready.evaluation.creator.MinExperienceCreator;
import com.localready.evaluation.creator.RuleEvaluatorCreator;

/**
 * Liskov Substitution as a test: every evaluator, reached through its Creator, keeps the
 * {@link RequirementEvaluator} contract. With no data at all it returns a result with a
 * reason instead of throwing, so the caller never needs to know which evaluator ran.
 */
class EvaluatorContractTest {

    /** Valid example params per rule type, as in the guide's §3.1. Add a line for every new type. */
    private static final Map<RuleType, Map<String, ?>> EXAMPLE_PARAMS = Map.of(
            RuleType.DOCUMENT_VALID, Map.of("documentTypes", List.of("ISO_45001", "OHSAS_18001"), "minRemainingDays", 0),
            RuleType.MIN_EXPERIENCE_YEARS, Map.of("years", 5),
            RuleType.MANUAL_CHECK, Map.of("guidance", "At least 2 similar projects in the last 3 years"));

    // Until Yaman's RuleCatalog exists, the creators are listed here.
    private static final List<RuleEvaluatorCreator> CREATORS = List.of(
            new DocumentValidCreator(), new MinExperienceCreator(), new ManualCheckCreator());

    private static final EvaluationContext EMPTY = EvaluationContext.builder(clockAt("2026-12-12")).build();

    private static final EvaluationContext FULL = EvaluationContext.builder(clockAt("2026-12-12"))
            .document(new DocumentFact(1L, "OHSAS_18001", null, LocalDate.parse("2026-10-01")))
            .document(new DocumentFact(2L, "ISO_9001", null, LocalDate.parse("2027-08-14")))
            .experienceYears(8)
            .build();

    static Stream<Arguments> creatorsAndContexts() {
        return CREATORS.stream()
                .map(creator -> Named.of(creator.getClass().getSimpleName(), creator))
                .flatMap(creator -> Stream.of(
                        Arguments.of(creator, "empty context", EMPTY),
                        Arguments.of(creator, "full context", FULL)));
    }

    @ParameterizedTest(name = "{0} / {1}")
    @MethodSource("creatorsAndContexts")
    @DisplayName("LSP: every evaluator returns a result with a reason and never throws")
    void everyEvaluatorReturnsAReasonedResult(RuleEvaluatorCreator creator, String label, EvaluationContext ctx) {
        var requirement = TestRequirement.of(creator.type(), EXAMPLE_PARAMS.get(creator.type()));

        assertThatNoException().isThrownBy(() -> creator.check(requirement, ctx));
        RequirementResult result = creator.check(requirement, ctx);
        assertThat(result.status()).isNotNull();
        assertThat(result.reason()).isNotBlank();
    }

    @ParameterizedTest(name = "{0} / {1}")
    @MethodSource("creatorsAndContexts")
    @DisplayName("LSP: a MISSING result tells the supplier what to do")
    void missingResultsSayWhatToDo(RuleEvaluatorCreator creator, String label, EvaluationContext ctx) {
        var requirement = TestRequirement.of(creator.type(), EXAMPLE_PARAMS.get(creator.type()));

        RequirementResult result = creator.check(requirement, ctx);

        if (result.status() == ResultStatus.MISSING) {
            assertThat(result.requiredAction()).isNotBlank();
        }
    }

    @Test
    @DisplayName("Every rule type has a Creator and example params")
    void everyRuleTypeIsCovered() {
        assertThat(CREATORS).extracting(RuleEvaluatorCreator::type)
                .containsExactlyInAnyOrder(RuleType.values());
        assertThat(EXAMPLE_PARAMS.keySet()).containsExactlyInAnyOrder(RuleType.values());
    }
}
