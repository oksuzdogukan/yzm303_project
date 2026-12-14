package com.localready.evaluation;

/**
 * Thrown when a criterion's parameters are missing or have the wrong type or value.
 *
 * <p>Creators throw it while building an evaluator. The criteria module calls
 * {@code RuleEvaluatorCreator.validate(...)} before publishing a criteria set,
 * so broken parameters are rejected before they ever reach an assessment.
 *
 * <p>It is an {@link IllegalArgumentException} because bad parameters are the caller's mistake:
 * the shared exception handler answers 400 Bad Request with this message as the detail
 * (shared contracts, decision 10.2).
 */
public class InvalidRuleParamsException extends IllegalArgumentException {

    public InvalidRuleParamsException(String message) {
        super(message);
    }
}
