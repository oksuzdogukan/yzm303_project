package com.localready.evaluation.creator;

import com.localready.evaluation.RequirementEvaluator;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.evaluation.evaluator.ManualCheckEvaluator;

/** ConcreteCreator for {@code MANUAL_CHECK}. Params: {@code guidance} (non-blank text for the reviewer). */
public class ManualCheckCreator extends RuleEvaluatorCreator {

    @Override
    public RuleType type() {
        return RuleType.MANUAL_CHECK;
    }

    @Override
    protected RequirementEvaluator createEvaluator(RuleParams params) {
        return new ManualCheckEvaluator(params.requireString("guidance"));
    }
}
