package com.localready.auth;

import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.CurrentUserProvider;
import com.localready.shared.security.UnauthenticatedException;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * The real "who is calling?" (shared-contracts.md, section 3): the user that
 * JwtAuthenticationFilter put into Spring Security's context from the token.
 *
 * <p>In the "dev" profile, com.localready.dev.DevHeaderCurrentUserProvider is used instead.
 */
@Component
@Profile("!dev")
public class JwtCurrentUserProvider implements CurrentUserProvider {

    @Override
    public CurrentUser current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CurrentUser user) {
            return user;
        }
        throw new UnauthenticatedException();
    }
}
