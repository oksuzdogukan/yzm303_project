package com.localready.shared.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Temporary stand-in until the auth module is merged. Every protected call answers 401.
 *
 * <p>Auth module (Berivan): add a {@link CurrentUserProvider} bean that reads the user from
 * Spring Security's context, then delete this class. The JWT must carry the user id ("uid"),
 * the role and the organization id so the provider can build a {@link CurrentUser}.
 */
@Configuration
@Profile("!dev")   // in the dev profile, com.localready.dev provides fakes instead
class NotIntegratedYetSecurity {

    @Bean
    CurrentUserProvider currentUserProvider() {
        return () -> {
            throw new UnauthenticatedException();
        };
    }
}
