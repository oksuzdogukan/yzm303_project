package com.localready.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity // allows @PreAuthorize("hasRole('ADMIN')") on controller methods
public class SecurityConfig {

    // Passwords are stored as BCrypt hashes (NFR-01), never as plain text.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Login goes only through POST /api/auth/login (AuthService + JWT), never through Spring Security's own
     * username/password login. Without this bean, Spring Boot creates an in-memory user with a random
     * password and prints it at startup ("Using generated security password"), which nobody needs.
     */
    @Bean
    public UserDetailsService noSpringSecurityLogin() {
        return username -> {
            throw new UsernameNotFoundException("Log in through /api/auth/login");
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtService jwtService,
                                                   Environment environment) throws Exception {
        // In the "dev" profile, login is the X-Dev-User header (com.localready.dev), not a JWT.
        // Spring Security cannot see that header, so it lets every request through and
        // CurrentUserProvider answers 401 / 403 inside the controllers.
        boolean dev = environment.matchesProfiles("dev");

        http
            // We use JWT in the Authorization header, not browser cookies,
            // so CSRF protection is not needed.
            .csrf(AbstractHttpConfigurer::disable)
            // The server keeps no session; every request carries its own token.
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> {
                auth.requestMatchers("/api/health", "/actuator/**").permitAll()
                    .requestMatchers("/api/auth/**").permitAll();
                if (dev) {
                    auth.anyRequest().permitAll();
                } else {
                    auth.anyRequest().authenticated();
                }
            })
            // No (valid) token on a protected URL -> 401 instead of the default 403.
            .exceptionHandling(e -> e
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            // Our filter must run before Spring's own login filter.
            .addFilterBefore(new JwtAuthenticationFilter(jwtService),
                    UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
