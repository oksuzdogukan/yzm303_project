package com.localready.auth;

import com.localready.organization.Role;
import com.localready.organization.User;

/** DTO: what the API returns. Never the entity, never the password hash. */
public record UserResponse(Long id, String email, String fullName, Role role, Long organizationId) {

    public static UserResponse from(User user) {
        Long orgId = user.getOrganization() == null ? null : user.getOrganization().getId();
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole(), orgId);
    }
}