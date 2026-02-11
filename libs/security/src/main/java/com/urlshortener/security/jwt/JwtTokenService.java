package com.urlshortener.security.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * JWT token service for authentication and authorization.
 * Thread-safe, stateless implementation.
 */
public class JwtTokenService {
    
    private final SecretKey signingKey;
    private final long accessTokenValidityMinutes;
    private final long refreshTokenValidityDays;
    private final String issuer;
    
    public JwtTokenService(String secret, long accessTokenValidityMinutes, 
                          long refreshTokenValidityDays, String issuer) {
        if (secret.length() < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 characters");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenValidityMinutes = accessTokenValidityMinutes;
        this.refreshTokenValidityDays = refreshTokenValidityDays;
        this.issuer = issuer;
    }
    
    /**
     * Generate an access token for a user.
     */
    public String generateAccessToken(String userId, String email, Set<String> scopes) {
        Instant now = Instant.now();
        Instant expiry = now.plus(accessTokenValidityMinutes, ChronoUnit.MINUTES);
        
        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(userId)
            .issuer(issuer)
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .claim("email", email)
            .claim("scopes", scopes)
            .claim("type", "access")
            .signWith(signingKey, Jwts.SIG.HS256)
            .compact();
    }
    
    /**
     * Generate a refresh token for a user.
     */
    public String generateRefreshToken(String userId) {
        Instant now = Instant.now();
        Instant expiry = now.plus(refreshTokenValidityDays, ChronoUnit.DAYS);
        
        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(userId)
            .issuer(issuer)
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .claim("type", "refresh")
            .signWith(signingKey, Jwts.SIG.HS256)
            .compact();
    }
    
    /**
     * Validate and parse a token.
     */
    public TokenClaims validateToken(String token) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
            
            return new TokenClaims(
                claims.getId(),
                claims.getSubject(),
                claims.get("email", String.class),
                claims.get("scopes", Set.class),
                claims.get("type", String.class),
                claims.getIssuedAt().toInstant(),
                claims.getExpiration().toInstant()
            );
        } catch (ExpiredJwtException e) {
            throw new TokenExpiredException("Token has expired", e);
        } catch (JwtException e) {
            throw new InvalidTokenException("Invalid token: " + e.getMessage(), e);
        }
    }
    
    /**
     * Check if token is expired.
     */
    public boolean isTokenExpired(String token) {
        try {
            validateToken(token);
            return false;
        } catch (TokenExpiredException e) {
            return true;
        }
    }
    
    /**
     * Token claims record.
     */
    public record TokenClaims(
        String tokenId,
        String userId,
        String email,
        Set<String> scopes,
        String type,
        Instant issuedAt,
        Instant expiresAt
    ) {
        public boolean hasScope(String scope) {
            return scopes != null && scopes.contains(scope);
        }
        
        public boolean isAccessToken() {
            return "access".equals(type);
        }
        
        public boolean isRefreshToken() {
            return "refresh".equals(type);
        }
    }
    
    // Custom exceptions
    public static class TokenExpiredException extends RuntimeException {
        public TokenExpiredException(String message, Throwable cause) {
            super(message, cause);
        }
    }
    
    public static class InvalidTokenException extends RuntimeException {
        public InvalidTokenException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
