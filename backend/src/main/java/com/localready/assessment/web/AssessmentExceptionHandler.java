package com.localready.assessment.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.localready.assessment.AssessmentNotFoundException;
import com.localready.assessment.AssessmentRuleException;
import com.localready.assessment.IllegalStateTransitionException;

/** HTTP answers for the assessment module's own exceptions. Shared ones: ApiExceptionHandler. */
@RestControllerAdvice
class AssessmentExceptionHandler {

    @ExceptionHandler(AssessmentNotFoundException.class)
    ProblemDetail notFound(AssessmentNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** Not allowed in the current status (e.g. deciding a DRAFT) or blocked by a workflow rule. */
    @ExceptionHandler({IllegalStateTransitionException.class, AssessmentRuleException.class})
    ProblemDetail conflict(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
