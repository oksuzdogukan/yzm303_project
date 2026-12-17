package com.localready.auth;

import com.localready.organization.User;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Creates and verifies signed JWT tokens. Knows nothing about HTTP or the database.
 *
 * <p>Token contents (shared-contracts.md, section 3): subject = e-mail, "uid" = user id,
 * "role" = role name, "orgId" = organization id (missing for ADMIN).
 */
@Service
public class JwtService {

    static final String UID = "uid";
    static final String ROLE = "role";
    static final String ORG_ID = "orgId";

    private final SecretKey key;
    private final long expirationMinutes;
    private final Clock clock; // injected, so tests can fix "now" (NFR-06)

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-minutes}") long expirationMinutes,
                      Clock clock) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
        this.clock = clock;
    }

    public String generateToken(User user) {
        Instant now = clock.instant();
        Long orgId = user.getOrganization() == null ? null : user.getOrganization().getId();
        return Jwts.builder()
                .subject(user.getEmail())
                .claim(UID, user.getId())
                .claim(ROLE, user.getRole().name())
                .claim(ORG_ID, orgId)   // a null value is simply left out of the token
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expirationMinutes, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    /** Throws JwtException if the token is forged, malformed or expired. */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Turns the claims of a valid token into the user that business modules work with.
     * Throws JwtException or IllegalArgumentException if a claim is missing or wrong.
     */
    public CurrentUser toCurrentUser(Claims claims) {
        Number uid = claims.get(UID, Number.class);
        String role = claims.get(ROLE, String.class);
        Number orgId = claims.get(ORG_ID, Number.class);
        if (uid == null || role == null) {
            throw new MalformedJwtException("Token has no uid or role");
        }
        return new CurrentUser(uid.longValue(), UserRole.valueOf(role),
                orgId == null ? null : orgId.longValue());
    }
}
