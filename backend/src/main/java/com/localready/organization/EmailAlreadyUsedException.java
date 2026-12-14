package com.localready.organization;

/** Another user already has this e-mail address. Mapped to 409 by OrganizationExceptionHandler. */
public class EmailAlreadyUsedException extends RuntimeException {

    public EmailAlreadyUsedException(String email) {
        super("Email already registered: " + email);
    }
}
