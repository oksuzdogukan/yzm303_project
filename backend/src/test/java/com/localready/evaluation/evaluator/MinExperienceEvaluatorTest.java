package com.localready.evaluation.evaluator;

import static com.localready.evaluation.TestRequirement.clockAt;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.ResultStatus;

class MinExperienceEvaluatorTest {

    private final MinExperienceEvaluator atLeastFive = new MinExperienceEvaluator(5);

    private static EvaluationContext withYears(Integer years) {
        return EvaluationContext.builder(clockAt("2026-12-12")).experienceYears(years).build();
    }

    @Test
    @DisplayName("Guide §3.2: 8 years in the profile, at least 5 required, is MET")
    void moreThanTheMinimumIsMet() {
        RequirementResult result = atLeastFive.evaluate(withYears(8));

        assertThat(result.status()).isEqualTo(ResultStatus.MET);
        assertThat(result.reason()).isEqualTo("Profile states 8 years; at least 5 required");
    }

    @Test
    @DisplayName("Boundary: exactly 5 years is MET")
    void exactlyTheMinimumIsMet() {
        assertThat(atLeastFive.evaluate(withYears(5)).status()).isEqualTo(ResultStatus.MET);
    }

    @Test
    @DisplayName("Boundary: 4 years is NOT_MET, with no required action")
    void lessThanTheMinimumIsNotMet() {
        RequirementResult result = atLeastFive.evaluate(withYears(4));

        assertThat(result.status()).isEqualTo(ResultStatus.NOT_MET);
        assertThat(result.reason()).isEqualTo("Profile states 4 years; at least 5 required");
        assertThat(result.requiredAction()).isNull();
    }

    @Test
    @DisplayName("Unknown experience is MISSING, no exception")
    void unknownExperienceIsMissing() {
        RequirementResult result = atLeastFive.evaluate(withYears(null));

        assertThat(result.status()).isEqualTo(ResultStatus.MISSING);
        assertThat(result.requiredAction()).isEqualTo("Add your years of experience to your profile");
    }
}
