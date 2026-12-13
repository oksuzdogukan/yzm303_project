package com.localready.shared.security;

import java.util.Objects;

/**
 * The logged-in user, as business modules need it.
 *
 * @param userId         id in the users table; written to the audit log as the actor
 * @param role           what the user may do
 * @param organizationId the supplier or buyer company the user belongs to; {@code null} for ADMIN
 */
public record CurrentUser(long userId, UserRole role, Long organizationId) {

    public CurrentUser {
        Objects.requireNonNull(role, "role");
        if (role != UserRole.ADMIN && organizationId == null) {
            throw new IllegalArgumentException(role + " user must belong to an organization");
        }
    }

    public boolean is(UserRole expected) {
        return role == expected;
    }

    /** True if the user works for {@code organizationId}. */
    public boolean belongsTo(long organizationId) {
        return this.organizationId != null && this.organizationId == organizationId;
    }
}
