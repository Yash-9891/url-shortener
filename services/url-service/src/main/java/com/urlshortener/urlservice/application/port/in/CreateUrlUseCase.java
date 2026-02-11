package com.urlshortener.urlservice.application.port.in;

import com.urlshortener.common.domain.UrlMapping;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Primary port for URL creation use cases.
 * Follows hexagonal architecture - this is the inbound port.
 */
public interface CreateUrlUseCase {
    
    /**
     * Create a new shortened URL.
     */
    UrlMapping createUrl(CreateUrlCommand command);
    
    /**
     * Command for creating a URL.
     */
    record CreateUrlCommand(
        String originalUrl,
        String userId,
        String customAlias,
        String brandedDomain,
        Instant expiresAt,
        Map<String, String> geoTargets,
        Map<String, String> deviceTargets,
        String password,
        Map<String, String> metadata
    ) {
        public CreateUrlCommand {
            if (originalUrl == null || originalUrl.isBlank()) {
                throw new IllegalArgumentException("Original URL cannot be null or blank");
            }
            if (geoTargets == null) geoTargets = Map.of();
            if (deviceTargets == null) deviceTargets = Map.of();
            if (metadata == null) metadata = Map.of();
        }
        
        public static Builder builder() {
            return new Builder();
        }
        
        public boolean hasCustomAlias() {
            return customAlias != null && !customAlias.isBlank();
        }
        
        public boolean hasBrandedDomain() {
            return brandedDomain != null && !brandedDomain.isBlank();
        }
        
        public static class Builder {
            private String originalUrl;
            private String userId;
            private String customAlias;
            private String brandedDomain;
            private Instant expiresAt;
            private Map<String, String> geoTargets = Map.of();
            private Map<String, String> deviceTargets = Map.of();
            private String password;
            private Map<String, String> metadata = Map.of();
            
            public Builder originalUrl(String originalUrl) { this.originalUrl = originalUrl; return this; }
            public Builder userId(String userId) { this.userId = userId; return this; }
            public Builder customAlias(String customAlias) { this.customAlias = customAlias; return this; }
            public Builder brandedDomain(String brandedDomain) { this.brandedDomain = brandedDomain; return this; }
            public Builder expiresAt(Instant expiresAt) { this.expiresAt = expiresAt; return this; }
            public Builder geoTargets(Map<String, String> geoTargets) { this.geoTargets = geoTargets; return this; }
            public Builder deviceTargets(Map<String, String> deviceTargets) { this.deviceTargets = deviceTargets; return this; }
            public Builder password(String password) { this.password = password; return this; }
            public Builder metadata(Map<String, String> metadata) { this.metadata = metadata; return this; }
            
            public CreateUrlCommand build() {
                return new CreateUrlCommand(originalUrl, userId, customAlias, brandedDomain,
                    expiresAt, geoTargets, deviceTargets, password, metadata);
            }
        }
    }
}
