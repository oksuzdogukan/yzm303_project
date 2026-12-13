package com.localready.shared.security;

/**
 * The four roles of the platform, as seen by business modules.
 * Same names as {@code organization.Role}; the auth module maps one to the other.
 */
public enum UserRole {
    SUPPLIER,
    BUYER,
    REVIEWER,
    ADMIN
}
