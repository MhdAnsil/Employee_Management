package com.telious.worksphere.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Issues and verifies JSON Web Tokens for the stateless REST API.
 *
 * <p>SECURITY notes:
 * <ul>
 *   <li>Signed with HS256 using a secret loaded from config/env (never hard-coded).
 *       The secret must be >= 32 bytes; jjwt rejects weaker keys for HS256.</li>
 *   <li>Short expiry (default 30 min) limits the damage window of a leaked token.</li>
 *   <li>We pin the issuer and verify the signature on every request, so a token we
 *       did not mint is rejected.</li>
 * </ul>
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationMinutes;
    private final String issuer;

    public JwtService(@Value("${worksphere.jwt.secret}") String secret,
                      @Value("${worksphere.jwt.expiration-minutes:30}") long expirationMinutes,
                      @Value("${worksphere.jwt.issuer:worksphere}") String issuer) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "worksphere.jwt.secret is not set. Copy application-local.yml.example "
                            + "to application-local.yml and set a Base64 secret (>= 32 bytes).");
        }
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.expirationMinutes = expirationMinutes;
        this.issuer = issuer;
    }

    /** Mint a signed token carrying the username (subject) and role claim. */
    public String generateToken(SecurityUser user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMinutes * 60_000);
        String role = user.getAuthorities().iterator().next().getAuthority(); // ROLE_*
        return Jwts.builder()
                .issuer(issuer)
                .subject(user.getUsername())
                .claim("role", role)
                .claim("uid", user.getUserId())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    /**
     * Verify signature + issuer + expiry and return the claims, or {@code null}
     * if the token is invalid/expired/tampered.
     */
    public Claims parse(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(issuer)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    public long getExpirationSeconds() {
        return expirationMinutes * 60;
    }
}
