
package com.localready.auth;
 
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
 
/** DTO: what the client sends to log in. */
public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password) {
}
 