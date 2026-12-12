package com.localready.evaluation.creator;

import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.InvalidRuleParamsException;
import com.localready.evaluation.RequirementEvaluator;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.RequirementSpec;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;

/**
 * Creator of the Factory Method pattern.
 *
 * <p>This class knows the steps of checking a criterion, but not which evaluator class
 * to build. That decision is left to {@link #createEvaluator(RuleParams)}, the factory
 * method, which each subclass overrides for its own rule type. Code that uses a creator
 * only sees {@link RequirementEvaluator}, never a concrete evaluator class.
 */
public abstract class RuleEvaluatorCreator {

    /** The rule type this creator handles. */
    public abstract RuleType type();

    /**
     * Factory method: reads and validates this rule type's parameters and builds the evaluator.
     *
     * @throws InvalidRuleParamsException if a parameter is missing or invalid
     */
    protected abstract RequirementEvaluator createEvaluator(RuleParams params);

    /** Checks one criterion: lets the subclass build the evaluator, then runs it. */
    public final RequirementResult check(RequirementSpec requirement, EvaluationContext ctx) {
        if (requirement.ruleType() != type()) {
            throw new IllegalArgumentException(getClass().getSimpleName() + " handles " + type()
                    + ", not " + requirement.ruleType());
        }
        RequirementEvaluator evaluator = createEvaluator(requirement.params());
        return evaluator.evaluate(ctx);
    }

    /**
     * Throws {@link InvalidRuleParamsException} if {@code params} cannot build an evaluator.
     * The criteria module calls this before saving, so parameter rules live in one place.
     */
    public final void validate(RuleParams params) {
        createEvaluator(params);
    }
}
