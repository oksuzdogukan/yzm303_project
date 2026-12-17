package com.localready.auth;

import com.localready.shared.security.CurrentUser;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Runs once per request. If the request carries a valid "Authorization: Bearer ..." token,
 * it stores the caller as a {@link CurrentUser} in Spring Security's context.
 * If there is no token or it is invalid, it does nothing and the request stays anonymous;
 * SecurityConfig then decides whether anonymous access is allowed for that URL.
 *
 * <p>Not a @Component on purpose: SecurityConfig creates it. As a @Component, Spring Boot would
 * also register it as a plain servlet filter, and every @WebMvcTest would try to load it.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith(PREFIX)) {
            try {
                CurrentUser user = jwtService.toCurrentUser(
                        jwtService.parse(header.substring(PREFIX.length())));
                var authentication = new UsernamePasswordAuthenticationToken(
                        user,                            // principal: read by JwtCurrentUserProvider
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name())));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JwtException | IllegalArgumentException e) {
                // forged, malformed or expired token, or bad claims: stay anonymous
                SecurityContextHolder.clearContext();
            }
        }

        chain.doFilter(request, response);
    }
}
