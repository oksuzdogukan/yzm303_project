package com.localready.document.validation;

/** An upload breaks a rule. An {@link IllegalArgumentException}, so ApiExceptionHandler answers 400. */
public class InvalidUploadException extends IllegalArgumentException {

    public InvalidUploadException(String message) {
        super(message);
    }
}
