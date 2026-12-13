package com.localready.assessment;

/** Thrown when an action is not allowed in the assessment's current status, e.g. decide() on a DRAFT. */
public class IllegalStateTransitionException extends RuntimeException {

    private final AssessmentStatus from;
    private final AssessmentStatus to;

    public IllegalStateTransitionException(AssessmentStatus from, AssessmentStatus to) {
        super("Assessment cannot move from " + from + " to " + to);
        this.from = from;
        this.to = to;
    }

    public AssessmentStatus from() {
        return from;
    }

    public AssessmentStatus to() {
        return to;
    }
}
