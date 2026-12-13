package com.localready.evaluation.creator;

import static com.localready.evaluation.TestRequirement.clockAt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.localready.evaluation.DocumentFact;
import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.InvalidRuleParamsException;
import com.localready.evaluation.ResultStatus;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.evaluation.TestRequirement;
import com.localready.evaluation.evaluator.DocumentValidEvaluator;
import com.localready.evaluation.evaluator.ManualCheckEvaluator;
import com.localready.evaluation.evaluator.MinExperienceEvaluator;

/** The three ConcreteCreators: which Product each builds, and how each validates its parameters. */
class ConcreteCreatorsTest {

    static Stream<Arguments> creators() {
        return Stream.of(
                Arguments.of(new DocumentValidCreator(), RuleType.DOCUMENT_VALID,
                        Map.of("documentTypes", List.of("ISO_9001"), "minRemainingDays", 30),
                        DocumentValidEvaluator.class),
                Arguments.of(new MinExperienceCreator(), RuleType.MIN_EXPERIENCE_YEARS,
                        Map.of("years", 5),
                        MinExperienceEvaluator.class),
                Arguments.of(new ManualCheckCreator(), RuleType.MANUAL_CHECK,
                        Map.of("guidance", "At least 2 similar projects in the last 3 years"),
                        ManualCheckEvaluator.class));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("creators")
    @DisplayName("TC-06: each Creator reports its rule type and builds the right Evaluator class")
    void eachCreatorBuildsItsOwnProduct(RuleEvaluatorCreator creator, RuleType type,
                                        Map<String, ?> params, Class<?> productClass) {
        assertThat(creator.type()).isEqualTo(type);
        assertThat(creator.createEvaluator(RuleParams.of(params))).isInstanceOf(productClass);
    }

    @Test
    @DisplayName("TC-05 (error): DocumentValidCreator params without minRemainingDays throw InvalidRuleParamsException")
    void documentValidWithoutMinRemainingDaysIsRejected() {
        var params = RuleParams.of(Map.of("documentTypes", List.of("ISO_9001")));

        assertThatThrownBy(() -> new DocumentValidCreator().validate(params))
                .isInstanceOf(InvalidRuleParamsException.class)
                .hasMessage("Parameter 'minRemainingDays' is missing");
    }

    @Test
    @DisplayName("DocumentValidCreator rejects an empty document list and negative days")
    void documentValidRejectsEmptyListAndNegativeDays() {
        var creator = new DocumentValidCreator();

        assertThatThrownBy(() -> creator.validate(RuleParams.of(
                Map.of("documentTypes", List.of(), "minRemainingDays", 30))))
                .isInstanceOf(InvalidRuleParamsException.class);
        assertThatThrownBy(() -> creator.validate(RuleParams.of(
                Map.of("documentTypes", List.of("ISO_9001"), "minRemainingDays", -1))))
                .isInstanceOf(InvalidRuleParamsException.class);
    }

    @Test
    @DisplayName("MinExperienceCreator rejects missing or negative years")
    void minExperienceRejectsMissingOrNegativeYears() {
        var creator = new MinExperienceCreator();

        assertThatThrownBy(() -> creator.validate(RuleParams.empty()))
                .isInstanceOf(InvalidRuleParamsException.class);
        assertThatThrownBy(() -> creator.validate(RuleParams.of(Map.of("years", -2))))
                .isInstanceOf(InvalidRuleParamsException.class);
    }

    @Test
    @DisplayName("ManualCheckCreator rejects blank guidance")
    void manualCheckRejectsBlankGuidance() {
        assertThatThrownBy(() -> new ManualCheckCreator().validate(RuleParams.of(Map.of("guidance", "  "))))
                .isInstanceOf(InvalidRuleParamsException.class);
    }

    @Test
    @DisplayName("check() runs end to end through the Creator with the guide's §3.1 params")
    void checkRunsTheGuideExampleThroughTheCreator() {
        var requirement = TestRequirement.of(RuleType.DOCUMENT_VALID,
                Map.of("documentTypes", List.of("ISO_9001"), "minRemainingDays", 30));
        var ctx = EvaluationContext.builder(clockAt("2026-12-12"))
                .document(new DocumentFact(7L, "ISO_9001", null, LocalDate.parse("2027-08-14")))
                .build();

        var result = new DocumentValidCreator().check(requirement, ctx);

        assertThat(result.status()).isEqualTo(ResultStatus.MET);
        assertThat(result.reason()).isEqualTo("Valid: ISO_9001, expires 2027-08-14");
    }
}
