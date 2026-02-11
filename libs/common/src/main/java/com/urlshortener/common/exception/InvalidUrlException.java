package com.urlshortener.common.exception;

/**
 * Thrown when URL validation fails.
 */
public class InvalidUrlException extends UrlShortenerException {
    
    public InvalidUrlException(String url, String reason) {
        super("INVALID_URL", "Invalid URL '" + url + "': " + reason);
    }
    
    public InvalidUrlException(String message) {
        super("INVALID_URL", message);
    }
}
