package com.localready.evaluation.creator;

import com.localready.evaluation.RequirementEvaluator;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.evaluation.evaluator.DocumentValidEvaluator;

/**
 * ConcreteCreator for {@code DOCUMENT_VALID}.
 * Params: {@code documentTypes} (non-empty list, any one suffices), {@code minRemainingDays} (≥ 0).
 */
public class DocumentValidCreator extends RuleEvaluatorCreator {

    @Override
    public RuleType type() {
        return RuleType.DOCUMENT_VALID;
    }

    @Override
    protected RequirementEvaluator createEvaluator(RuleParams params) {
        return new DocumentValidEvaluator(
                params.requireStringList("documentTypes"),
                params.requireNonNegativeInt("minRemainingDays"));
    }
}
