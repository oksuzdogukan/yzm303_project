package com.localready.organization;

/** No user with this id. Mapped to 404 by OrganizationExceptionHandler. */
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(long userId) {
        super("User " + userId + " not found");
    }
}
