package com.localready.shared.security;

/** The user is logged in but may not do this. Mapped to 403. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
