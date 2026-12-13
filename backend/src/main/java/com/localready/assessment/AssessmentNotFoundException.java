package com.localready.assessment;

public class AssessmentNotFoundException extends RuntimeException {

    public AssessmentNotFoundException(long id) {
        super("Assessment " + id + " not found");
    }
}
