package com.localready.evaluation.evaluator;

import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.RequirementEvaluator;
import com.localready.evaluation.RequirementResult;

/**
 * ConcreteProduct for {@code MANUAL_CHECK}: a criterion a person has to judge, e.g. reference projects.
 * Always PENDING_REVIEW; the reviewer's verdict later replaces this result.
 */
public final class ManualCheckEvaluator implements RequirementEvaluator {

    private final String guidance;

    /** Built by {@code ManualCheckCreator}, which has already validated the parameter. */
    public ManualCheckEvaluator(String guidance) {
        this.guidance = guidance;
    }

    @Override
    public RequirementResult evaluate(EvaluationContext ctx) {
        return RequirementResult.pendingReview("Awaiting reviewer: " + guidance);
    }
}
