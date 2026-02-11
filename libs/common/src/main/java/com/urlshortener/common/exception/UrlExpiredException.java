package com.urlshortener.common.exception;

/**
 * Thrown when URL has expired.
 */
public class UrlExpiredException extends UrlShortenerException {
    
    public UrlExpiredException(String shortCode) {
        super("URL_EXPIRED", "URL has expired: " + shortCode);
    }
}
