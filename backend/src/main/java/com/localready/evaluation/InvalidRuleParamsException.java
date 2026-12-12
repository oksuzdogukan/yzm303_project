package com.localready.evaluation;

/**
 * Thrown when a criterion's parameters are missing or have the wrong type or value.
 *
 * <p>Creators throw it while building an evaluator. The criteria module calls
 * {@code RuleEvaluatorCreator.validate(...)} before publishing a criteria set,
 * so broken parameters are rejected before they ever reach an assessment.
 */
public class InvalidRuleParamsException extends RuntimeException {

    public InvalidRuleParamsException(String message) {
        super(message);
    }
}
