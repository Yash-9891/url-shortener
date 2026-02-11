package com.urlshortener.urlservice.application.service;

import com.urlshortener.security.jwt.JwtTokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * User authentication and management service.
 * Handles signup, login, and token operations.
 */
@Service
public class UserService {
    
    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    
    private final JwtTokenService jwtService;
    private final BCryptPasswordEncoder passwordEncoder;
    
    // In-memory user storage (replace with database in production)
    private final Map<String, UserRecord> usersByEmail = new ConcurrentHashMap<>();
    private final Map<String, UserRecord> usersById = new ConcurrentHashMap<>();
    
    public UserService(
            @Value("${jwt.secret:your-256-bit-secret-key-here-must-be-at-least-32-chars}") String jwtSecret,
            @Value("${jwt.access-token-validity-minutes:15}") long accessTokenValidity,
            @Value("${jwt.refresh-token-validity-days:7}") long refreshTokenValidity) {
        this.jwtService = new JwtTokenService(jwtSecret, accessTokenValidity, refreshTokenValidity, "shortify.ai");
        this.passwordEncoder = new BCryptPasswordEncoder();
    }
    
    /**
     * Register a new user.
     */
    public AuthResult signup(String email, String password, String name) {
        // Validate inputs
        if (email == null || !email.matches("^[^@]+@[^@]+\\.[^@]+$")) {
            throw new IllegalArgumentException("Invalid email format");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }
        
        // Check if user exists
        if (usersByEmail.containsKey(email.toLowerCase())) {
            throw new IllegalArgumentException("Email already registered");
        }
        
        // Create user
        String userId = UUID.randomUUID().toString();
        String passwordHash = passwordEncoder.encode(password);
        UserRecord user = new UserRecord(
            userId,
            email.toLowerCase(),
            passwordHash,
            name.trim(),
            "free",
            Instant.now()
        );
        
        usersByEmail.put(email.toLowerCase(), user);
        usersById.put(userId, user);
        
        log.info("User registered: {}", email);
        
        // Generate tokens
        return generateAuthResult(user);
    }
    
    /**
     * Authenticate user with email and password.
     */
    public AuthResult login(String email, String password) {
        if (email == null || password == null) {
            throw new IllegalArgumentException("Email and password are required");
        }
        
        UserRecord user = usersByEmail.get(email.toLowerCase());
        if (user == null) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        
        if (!passwordEncoder.matches(password, user.passwordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        
        log.info("User logged in: {}", email);
        return generateAuthResult(user);
    }
    
    /**
     * Refresh access token using refresh token.
     */
    public AuthResult refreshToken(String refreshToken) {
        try {
            var claims = jwtService.validateToken(refreshToken);
            if (!claims.isRefreshToken()) {
                throw new IllegalArgumentException("Invalid refresh token");
            }
            
            UserRecord user = usersById.get(claims.userId());
            if (user == null) {
                throw new IllegalArgumentException("User not found");
            }
            
            return generateAuthResult(user);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid or expired refresh token");
        }
    }
    
    /**
     * Get user from access token.
     */
    public UserDto getUserFromToken(String accessToken) {
        var claims = jwtService.validateToken(accessToken);
        if (!claims.isAccessToken()) {
            throw new IllegalArgumentException("Invalid access token");
        }
        
        UserRecord user = usersById.get(claims.userId());
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }
        
        return toUserDto(user);
    }
    
    private AuthResult generateAuthResult(UserRecord user) {
        Set<String> scopes = Set.of("url:read", "url:write", "analytics:read");
        String accessToken = jwtService.generateAccessToken(user.id(), user.email(), scopes);
        String refreshToken = jwtService.generateRefreshToken(user.id());
        
        return new AuthResult(accessToken, refreshToken, toUserDto(user));
    }
    
    private UserDto toUserDto(UserRecord user) {
        return new UserDto(user.id(), user.email(), user.name(), user.tier());
    }
    
    // Records
    
    public record UserRecord(
        String id,
        String email,
        String passwordHash,
        String name,
        String tier,
        Instant createdAt
    ) {}
    
    public record UserDto(
        String id,
        String email,
        String name,
        String tier
    ) {}
    
    public record AuthResult(
        String accessToken,
        String refreshToken,
        UserDto user
    ) {}
}
