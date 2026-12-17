package com.localready.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.localready.organization.Organization;
import com.localready.organization.OrganizationType;
import com.localready.organization.Role;
import com.localready.organization.User;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import static org.hamcrest.Matchers.nullValue;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The real security chain: SecurityConfig + JwtAuthenticationFilter + JwtCurrentUserProvider,
 * checked through GET /api/me. "Now" is fixed with a Clock (NFR-06).
 */
@WebMvcTest(MeController.class)
@Import({SecurityConfig.class, JwtService.class, JwtCurrentUserProvider.class, JwtSecurityTest.FixedClock.class})
class JwtSecurityTest {

    static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    static final String SECRET = "dev-only-secret-change-me-dev-only-secret-change-me";

    @TestConfiguration
    static class FixedClock {
        @Bean
        Clock clock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;

    private static User user(long id, Role role, Long orgId) {
        Organization org = null;
        if (orgId != null) {
            org = new Organization("ABC Kaynak", OrganizationType.SUPPLIER);
            ReflectionTestUtils.setField(org, "id", orgId);
        }
        User user = new User("ali@abc.com", "hash", "Ali Veli", role, org);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void noTokenIs401() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void validTokenGivesUserIdRoleAndOrganization() throws Exception {
        String token = jwtService.generateToken(user(7L, Role.SUPPLIER, 3L));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.role").value("SUPPLIER"))
                .andExpect(jsonPath("$.organizationId").value(3));
    }

    @Test
    void adminHasNoOrganization() throws Exception {
        String token = jwtService.generateToken(user(1L, Role.ADMIN, null));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.organizationId").value(nullValue()));
    }

    @Test
    void expiredTokenIs401() throws Exception {
        // made two hours ago; tokens live 60 minutes
        var past = new JwtService(SECRET, 60, Clock.fixed(NOW.minusSeconds(2 * 3600), ZoneOffset.UTC));
        String token = past.generateToken(user(7L, Role.SUPPLIER, 3L));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithAnotherKeyIs401() throws Exception {
        var forger = new JwtService("another-secret-another-secret-another-secret-123",
                60, Clock.fixed(NOW, ZoneOffset.UTC));
        String token = forger.generateToken(user(7L, Role.ADMIN, null));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void garbageTokenIs401() throws Exception {
        mvc.perform(get("/api/me").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }
}
