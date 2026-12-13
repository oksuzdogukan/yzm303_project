package com.localready.shared.security;

/** No valid login. Mapped to 401. */
public class UnauthenticatedException extends RuntimeException {

    public UnauthenticatedException() {
        super("Login required");
    }
}
