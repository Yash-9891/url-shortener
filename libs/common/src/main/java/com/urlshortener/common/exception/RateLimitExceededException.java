package com.urlshortener.common.exception;

/**
 * Thrown when rate limit is exceeded.
 */
public class RateLimitExceededException extends UrlShortenerException {
    
    private final long retryAfterSeconds;
    
    public RateLimitExceededException(String identifier, long retryAfterSeconds) {
        super("RATE_LIMIT_EXCEEDED", 
            "Rate limit exceeded for: " + identifier + ". Retry after " + retryAfterSeconds + " seconds");
        this.retryAfterSeconds = retryAfterSeconds;
    }
    
    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
