package com.telious.worksphere.dto;

/** Response body for a successful API login: a signed JWT the client sends back
 *  as {@code Authorization: Bearer <token>} on subsequent /api/** calls. */
public record ApiTokenResponse(
        String token,
        String tokenType,
        long expiresInSeconds
) {
    public static ApiTokenResponse bearer(String token, long expiresInSeconds) {
        return new ApiTokenResponse(token, "Bearer", expiresInSeconds);
    }
}
