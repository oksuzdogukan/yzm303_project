package com.localready.criteria.web;

import com.localready.criteria.CriteriaSetNotFoundException;
import com.localready.criteria.CriteriaVersionNotFoundException;
import com.localready.criteria.RequirementNotFoundException;
import com.localready.criteria.ImmutableVersionException;
import com.localready.criteria.InvalidVersionStateException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class CriteriaExceptionHandler {

    @ExceptionHandler({
            CriteriaSetNotFoundException.class,
            CriteriaVersionNotFoundException.class,
            RequirementNotFoundException.class
    })
    public ProblemDetail missing(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({ImmutableVersionException.class, InvalidVersionStateException.class})
    public ProblemDetail conflict(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
