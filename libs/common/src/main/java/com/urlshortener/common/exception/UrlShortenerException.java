package com.urlshortener.common.exception;

/**
 * Base exception for all URL shortener domain errors.
 */
public abstract class UrlShortenerException extends RuntimeException {
    
    private final String errorCode;
    
    protected UrlShortenerException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
    
    protected UrlShortenerException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    public String getErrorCode() {
        return errorCode;
    }
}
