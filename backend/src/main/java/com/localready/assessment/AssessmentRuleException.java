package com.localready.assessment;

/**
 * A workflow rule blocks the action, e.g. deciding before the evaluation ran.
 * Extends IllegalStateException so callers may treat it as one; mapped to 409.
 */
public class AssessmentRuleException extends IllegalStateException {

    public AssessmentRuleException(String message) {
        super(message);
    }
}
