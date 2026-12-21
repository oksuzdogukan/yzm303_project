package com.localready.auth;

import com.localready.organization.Passwords;
import com.localready.organization.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** DTO: what the client sends to register. Validated on the server (NFR-02). */
public record RegisterRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = Passwords.MIN_LENGTH, max = Passwords.MAX_LENGTH) String password,
        @NotBlank @Size(max = 150) String fullName,
        @NotNull Role role,
        @NotBlank @Size(max = 200) String organizationName) {
}