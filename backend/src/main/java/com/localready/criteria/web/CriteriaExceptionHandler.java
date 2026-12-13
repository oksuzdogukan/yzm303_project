package com.localready.criteria.web;
import com.localready.criteria.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestControllerAdvice
public class CriteriaExceptionHandler {
    @ExceptionHandler({CriteriaSetNotFoundException.class, CriteriaVersionNotFoundException.class, RequirementNotFoundException.class})
    public ProblemDetail missing(RuntimeException e) { return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,e.getMessage()); }
    @ExceptionHandler({ImmutableVersionException.class, InvalidVersionStateException.class})
    public ProblemDetail conflict(RuntimeException e) { return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,e.getMessage()); }
}
