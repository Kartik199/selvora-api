package com.selvora.infrastructure.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
@Slf4j
public class JwtTokenProvider {
    private final SecretKey jwtSecret;
    private final long jwtExpirationInMs;


    public JwtTokenProvider(@Value("${app.jwt.secret:your-256-bit-secret-key-must-be-at-least-256-bits-long-minimum-32-characters}") String secret, @Value("${app.jwt.expiration:86400000}") long expiration) {

        if (secret.length() < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 characters long");
        }
        this.jwtSecret = Keys.hmacShaKeyFor(secret.getBytes());
        this.jwtExpirationInMs = expiration;

    }

    public String generateToken(Long userId, String username) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpirationInMs);

        return Jwts.builder().subject(userId.toString()).claim("username", username).issuedAt(now).expiration(expiryDate).signWith(jwtSecret, Jwts.SIG.HS512).compact();

    }

    public Long getUserIdFromToken(String token) {
        try {
            return Long.valueOf(Jwts.parser().verifyWith(jwtSecret).build().parseSignedClaims(token).getPayload().getSubject());
        } catch (JwtException | NumberFormatException e) {
            log.error("Failed to get user ID from token", e);
            throw new JwtException("Invalid token");
        }
    }

    public String getUserNameFromToken(String token) {
        try {
            return Jwts.parser().verifyWith(jwtSecret).build().parseSignedClaims(token).getPayload().get("username", String.class);
        } catch (JwtException e) {
            log.error("Failed to get username from token", e);
            throw new JwtException("Invalid Token");
        }
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(jwtSecret).build().parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.error("JWT validation failed: {}", e.getMessage());
            return false;
        }
    }

    public String extractTokenFromBearer(String bearerToken) {
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
