package com.urlshortener.urlservice.application.port.in;

/**
 * Primary port for URL management use cases (update, delete).
 */
public interface ManageUrlUseCase {
    
    /**
     * Deactivate a URL.
     */
    void deactivateUrl(String shortCode, String userId);
    
    /**
     * Reactivate a URL.
     */
    void reactivateUrl(String shortCode, String userId);
    
    /**
     * Update URL expiration.
     */
    void updateExpiration(String shortCode, String userId, java.time.Instant newExpiry);
    
    /**
     * Delete a URL permanently (soft delete - marks as inactive).
     */
    void deleteUrl(String shortCode, String userId);
}
