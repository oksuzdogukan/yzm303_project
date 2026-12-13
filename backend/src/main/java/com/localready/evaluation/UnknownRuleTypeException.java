package com.localready.evaluation;

public class UnknownRuleTypeException extends RuntimeException {
    public UnknownRuleTypeException(RuleType type) {
        super("Unsupported rule type: " + type);
    }
}
