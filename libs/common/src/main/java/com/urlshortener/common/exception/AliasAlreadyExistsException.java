package com.urlshortener.common.exception;

/**
 * Thrown when custom alias is already taken.
 */
public class AliasAlreadyExistsException extends UrlShortenerException {
    
    public AliasAlreadyExistsException(String alias) {
        super("ALIAS_EXISTS", "Custom alias already exists: " + alias);
    }
}
