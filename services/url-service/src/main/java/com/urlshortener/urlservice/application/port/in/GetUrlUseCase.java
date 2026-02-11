package com.urlshortener.urlservice.application.port.in;

import com.urlshortener.common.domain.UrlMapping;

import java.util.List;
import java.util.Optional;

/**
 * Primary port for URL retrieval use cases.
 */
public interface GetUrlUseCase {
    
    /**
     * Get URL mapping by short code.
     */
    Optional<UrlMapping> getUrl(String shortCode);
    
    /**
     * Get URL mapping by short code, only if accessible (active and not expired).
     */
    Optional<UrlMapping> getAccessibleUrl(String shortCode);
    
    /**
     * Check if a short code exists.
     */
    boolean exists(String shortCode);
    
    /**
     * Check if a custom alias is available.
     */
    boolean isAliasAvailable(String alias);
    
    /**
     * Get all URLs created by a specific user.
     */
    List<UrlMapping> getUrlsByUser(String userId);
}
