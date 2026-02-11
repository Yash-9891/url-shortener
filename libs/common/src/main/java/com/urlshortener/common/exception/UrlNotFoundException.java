package com.urlshortener.common.exception;

/**
 * Thrown when requested URL is not found.
 */
public class UrlNotFoundException extends UrlShortenerException {
    
    public UrlNotFoundException(String shortCode) {
        super("URL_NOT_FOUND", "URL not found: " + shortCode);
    }
}
