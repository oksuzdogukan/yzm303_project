package com.localready.evaluation.creator;

import com.localready.evaluation.RequirementEvaluator;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.evaluation.evaluator.MinExperienceEvaluator;

/** ConcreteCreator for {@code MIN_EXPERIENCE_YEARS}. Params: {@code years} (≥ 0). */
public class MinExperienceCreator extends RuleEvaluatorCreator {

    @Override
    public RuleType type() {
        return RuleType.MIN_EXPERIENCE_YEARS;
    }

    @Override
    protected RequirementEvaluator createEvaluator(RuleParams params) {
        return new MinExperienceEvaluator(params.requireNonNegativeInt("years"));
    }
}
