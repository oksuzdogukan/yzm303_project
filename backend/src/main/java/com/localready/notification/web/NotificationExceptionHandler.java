package com.localready.notification.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.localready.notification.inapp.NotificationNotFoundException;

/** HTTP answers for the notification module's own exceptions. Shared ones: ApiExceptionHandler. */
@RestControllerAdvice
class NotificationExceptionHandler {

    @ExceptionHandler(NotificationNotFoundException.class)
    ProblemDetail notFound(NotificationNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}
