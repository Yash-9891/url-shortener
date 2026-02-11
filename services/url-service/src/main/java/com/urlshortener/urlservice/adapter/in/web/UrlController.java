package com.urlshortener.urlservice.adapter.in.web;

import com.urlshortener.common.domain.UrlMapping;
import com.urlshortener.urlservice.application.port.in.CreateUrlUseCase;
import com.urlshortener.urlservice.application.port.in.CreateUrlUseCase.CreateUrlCommand;
import com.urlshortener.urlservice.application.port.in.GetUrlUseCase;
import com.urlshortener.urlservice.application.port.in.ManageUrlUseCase;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST controller for URL operations.
 * Implements the inbound adapter in hexagonal architecture.
 */
@RestController
@RequestMapping("/api/v1/urls")
@Tag(name = "URL API", description = "URL shortening and management endpoints")
@CrossOrigin(origins = "http://localhost:5173") // Allow frontend access
public class UrlController {
    
    private static final Logger log = LoggerFactory.getLogger(UrlController.class);
    
    private final CreateUrlUseCase createUrlUseCase;
    private final GetUrlUseCase getUrlUseCase;
    private final ManageUrlUseCase manageUrlUseCase;
    private final String baseUrl;
    private final String jwtSecret;
    
    public UrlController(
            CreateUrlUseCase createUrlUseCase,
            GetUrlUseCase getUrlUseCase,
            ManageUrlUseCase manageUrlUseCase,
            @Value("${app.base-url}") String baseUrl,
            @Value("${jwt.secret:your-256-bit-secret-key-here-must-be-at-least-32-chars}") String jwtSecret) {
        this.createUrlUseCase = createUrlUseCase;
        this.getUrlUseCase = getUrlUseCase;
        this.manageUrlUseCase = manageUrlUseCase;
        this.baseUrl = baseUrl;
        this.jwtSecret = jwtSecret;
    }
    
    private String extractUserIdFromToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        try {
            String token = authHeader.substring(7);
            Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();
            return claims.getSubject();
        } catch (Exception e) {
            log.warn("Failed to parse JWT: {}", e.getMessage());
            return null;
        }
    }
    
    @PostMapping
    @Operation(summary = "Create a shortened URL")
    public ResponseEntity<UrlResponse> createUrl(
            @Valid @RequestBody CreateUrlRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserId) {
        
        String userId = headerUserId != null ? headerUserId : extractUserIdFromToken(authHeader);
        log.info("Creating URL for user: {}", userId);
        
        CreateUrlCommand command = CreateUrlCommand.builder()
            .originalUrl(request.originalUrl())
            .userId(userId)
            .customAlias(request.customAlias())
            .brandedDomain(request.brandedDomain())
            .expiresAt(request.expiresAt())
            .geoTargets(request.geoTargets())
            .deviceTargets(request.deviceTargets())
            .metadata(request.metadata())
            .build();
        
        UrlMapping created = createUrlUseCase.createUrl(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(UrlResponse.from(created, baseUrl));
    }
    
    @GetMapping("/my")
    @Operation(summary = "Get all URLs for current user")
    public ResponseEntity<List<UrlResponse>> getMyUrls(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        String userId = extractUserIdFromToken(authHeader);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Collections.emptyList());
        }
        
        log.info("Fetching URLs for user: {}", userId);
        List<UrlMapping> urls = getUrlUseCase.getUrlsByUser(userId);
        List<UrlResponse> responses = urls.stream()
            .map(m -> UrlResponse.from(m, baseUrl))
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(responses);
    }
    
    @GetMapping("/{shortCode}")
    @Operation(summary = "Get URL details by short code")
    public ResponseEntity<UrlResponse> getUrl(@PathVariable String shortCode) {
        return getUrlUseCase.getUrl(shortCode)
            .map(mapping -> UrlResponse.from(mapping, baseUrl))
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
    
    @DeleteMapping("/{shortCode}")
    @Operation(summary = "Deactivate a URL")
    public ResponseEntity<Void> deleteUrl(
            @PathVariable String shortCode,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        
        manageUrlUseCase.deactivateUrl(shortCode, userId);
        return ResponseEntity.noContent().build();
    }
    
    @GetMapping("/{shortCode}/available")
    @Operation(summary = "Check if alias is available")
    public ResponseEntity<AvailabilityResponse> checkAvailability(@PathVariable String shortCode) {
        boolean available = getUrlUseCase.isAliasAvailable(shortCode);
        return ResponseEntity.ok(new AvailabilityResponse(shortCode, available));
    }
    
    // Request/Response DTOs
    
    public record CreateUrlRequest(
        @NotBlank(message = "Original URL is required")
        @Size(max = 2048, message = "URL must not exceed 2048 characters")
        String originalUrl,
        
        @Pattern(regexp = "^[a-zA-Z0-9-_]{3,20}$", message = "Invalid alias format")
        String customAlias,
        
        String brandedDomain,
        
        Instant expiresAt,
        
        Map<String, String> geoTargets,
        
        Map<String, String> deviceTargets,
        
        String password,
        
        Map<String, String> metadata
    ) {}
    
    public record UrlResponse(
        String shortCode,
        String shortUrl,
        String originalUrl,
        Instant createdAt,
        Instant expiresAt,
        boolean isActive,
        boolean isCustomAlias,
        String brandedDomain
    ) {
        public static UrlResponse from(UrlMapping mapping, String defaultBaseUrl) {
            String baseUrl = mapping.brandedDomain() != null 
                ? "https://" + mapping.brandedDomain() 
                : defaultBaseUrl;
            
            return new UrlResponse(
                mapping.shortCode(),
                baseUrl + "/" + mapping.shortCode(),
                mapping.originalUrl(),
                mapping.createdAt(),
                mapping.expiresAt(),
                mapping.isActive(),
                mapping.isCustomAlias(),
                mapping.brandedDomain()
            );
        }
    }
    
    public record AvailabilityResponse(
        String alias,
        boolean available
    ) {}
}
