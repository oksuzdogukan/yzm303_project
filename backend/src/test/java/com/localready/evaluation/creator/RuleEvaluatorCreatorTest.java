package com.localready.evaluation.creator;

import static com.localready.evaluation.TestRequirement.clockAt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.InvalidRuleParamsException;
import com.localready.evaluation.RequirementEvaluator;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.evaluation.TestRequirement;

/** Tests the Creator's own steps with a minimal subclass, independent of the real rule types. */
class RuleEvaluatorCreatorTest {

    /** Builds an evaluator that reports the "years" parameter it was given. */
    static class EchoCreator extends RuleEvaluatorCreator {
        @Override
        public RuleType type() {
            return RuleType.MIN_EXPERIENCE_YEARS;
        }

        @Override
        protected RequirementEvaluator createEvaluator(RuleParams params) {
            int years = params.requireInt("years");
            return ctx -> RequirementResult.met("years=" + years);
        }
    }

    private final EchoCreator creator = new EchoCreator();
    private final EvaluationContext ctx = EvaluationContext.builder(clockAt("2026-12-12")).build();

    @Test
    void checkRunsTheEvaluatorBuiltByTheFactoryMethod() {
        var requirement = TestRequirement.of(RuleType.MIN_EXPERIENCE_YEARS, Map.of("years", 5));

        assertThat(creator.check(requirement, ctx).reason()).isEqualTo("years=5");
    }

    @Test
    void checkRefusesAnotherRuleType() {
        var requirement = TestRequirement.of(RuleType.MANUAL_CHECK, Map.of("years", 5));

        assertThatThrownBy(() -> creator.check(requirement, ctx)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validateAcceptsGoodParamsAndRejectsBadOnes() {
        creator.validate(RuleParams.of(Map.of("years", 5)));

        assertThatThrownBy(() -> creator.validate(RuleParams.empty()))
                .isInstanceOf(InvalidRuleParamsException.class);
    }
}
