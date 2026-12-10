
package com.localready.auth;
 
/** DTO: the token the client must send in "Authorization: Bearer ..." on later requests. */
public record LoginResponse(String token, String tokenType, UserResponse user) {
 
    public static LoginResponse bearer(String token, UserResponse user) {
        return new LoginResponse(token, "Bearer", user);
    }
}
 