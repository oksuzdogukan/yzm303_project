package com.localready.shared.security;

/**
 * Who is calling? Implemented by the auth module from the validated JWT.
 *
 * <p>Controllers depend on this interface instead of on Spring Security classes,
 * so they are tested with a fake user and do not care how login works (DIP).
 */
public interface CurrentUserProvider {

    /** @throws UnauthenticatedException if the request carries no valid token */
    CurrentUser current();
}
