package com.urlshortener.redirectservice.handler;

import com.urlshortener.common.domain.UrlMapping;
import com.urlshortener.common.event.UrlClickedEvent;
import com.urlshortener.redirectservice.service.UrlLookupService;
import com.urlshortener.redirectservice.service.ClickEventService;
import com.urlshortener.security.useragent.UserAgentParser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.HandlerFunction;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.net.URI;

/**
 * Reactive handler for URL redirects.
 * Optimized for minimal latency with non-blocking operations.
 */
@Component
public class RedirectHandler implements HandlerFunction<ServerResponse> {
    
    private static final Logger log = LoggerFactory.getLogger(RedirectHandler.class);
    
    private final UrlLookupService urlLookupService;
    private final ClickEventService clickEventService;
    private final UserAgentParser userAgentParser;
    
    public RedirectHandler(
            UrlLookupService urlLookupService,
            ClickEventService clickEventService,
            UserAgentParser userAgentParser) {
        this.urlLookupService = urlLookupService;
        this.clickEventService = clickEventService;
        this.userAgentParser = userAgentParser;
    }
    
    @Override
    public Mono<ServerResponse> handle(ServerRequest request) {
        String shortCode = request.pathVariable("shortCode");
        
        return urlLookupService.lookup(shortCode)
            .flatMap(mapping -> handleRedirect(request, mapping))
            .switchIfEmpty(handleNotFound(shortCode));
    }
    
    private Mono<ServerResponse> handleRedirect(ServerRequest request, UrlMapping mapping) {
        // Check if URL is accessible
        if (!mapping.isAccessible()) {
            if (mapping.isExpired()) {
                return handleExpired(mapping.shortCode());
            }
            return handleDeactivated(mapping.shortCode());
        }
        
        // Determine target URL (with geo/device routing)
        String targetUrl = determineTargetUrl(request, mapping);
        
        // Fire click event asynchronously (don't block redirect)
        emitClickEvent(request, mapping);
        
        // Perform redirect
        HttpStatus redirectStatus = mapping.isCustomAlias() ? 
            HttpStatus.MOVED_PERMANENTLY :  // 301 for custom aliases (cacheable)
            HttpStatus.FOUND;                // 302 for generated codes
        
        log.debug("Redirecting {} -> {} ({})", mapping.shortCode(), targetUrl, redirectStatus);
        
        return ServerResponse
            .status(redirectStatus)
            .header(HttpHeaders.LOCATION, targetUrl)
            .header(HttpHeaders.CACHE_CONTROL, getCacheControl(redirectStatus))
            .build();
    }
    
    private String determineTargetUrl(ServerRequest request, UrlMapping mapping) {
        // Check geo targeting
        String country = request.headers().firstHeader("CF-IPCountry"); // Cloudflare
        if (country == null) {
            country = request.headers().firstHeader("X-Country-Code"); // Custom
        }
        
        if (country != null && mapping.geoTargets().containsKey(country)) {
            return mapping.geoTargets().get(country);
        }
        
        // Check device targeting
        String userAgent = request.headers().firstHeader(HttpHeaders.USER_AGENT);
        if (userAgent != null && !mapping.deviceTargets().isEmpty()) {
            var uaInfo = userAgentParser.parse(userAgent);
            String deviceType = uaInfo.deviceType().getValue();
            if (mapping.deviceTargets().containsKey(deviceType)) {
                return mapping.deviceTargets().get(deviceType);
            }
        }
        
        return mapping.originalUrl();
    }
    
    private void emitClickEvent(ServerRequest request, UrlMapping mapping) {
        try {
            String userAgent = request.headers().firstHeader(HttpHeaders.USER_AGENT);
            var uaInfo = userAgentParser.parse(userAgent);
            
            String ipAddress = extractClientIp(request);
            String referrer = request.headers().firstHeader(HttpHeaders.REFERER);
            String country = request.headers().firstHeader("CF-IPCountry");
            
            UrlClickedEvent event = UrlClickedEvent.builder()
                .shortCode(mapping.shortCode())
                .originalUrl(mapping.originalUrl())
                .countryCode(country)
                .deviceType(uaInfo.deviceType().getValue())
                .os(uaInfo.os())
                .browser(uaInfo.browser())
                .isBot(uaInfo.isBot())
                .referrerUrl(referrer)
                .userAgent(userAgent)
                .ipHash(hashIp(ipAddress))
                .build();
            
            // Fire and forget - don't block redirect
            clickEventService.publishClick(event);
            
        } catch (Exception e) {
            // Never fail redirect due to analytics
            log.warn("Failed to emit click event for {}: {}", mapping.shortCode(), e.getMessage());
        }
    }
    
    private String extractClientIp(ServerRequest request) {
        ServerHttpRequest httpRequest = request.exchange().getRequest();
        
        // Check forwarded headers (from load balancer/CDN)
        String xff = httpRequest.getHeaders().getFirst("X-Forwarded-For");
        if (xff != null && !xff.isEmpty()) {
            return xff.split(",")[0].trim();
        }
        
        String realIp = httpRequest.getHeaders().getFirst("X-Real-IP");
        if (realIp != null && !realIp.isEmpty()) {
            return realIp;
        }
        
        // Fallback to remote address
        var remoteAddress = httpRequest.getRemoteAddress();
        return remoteAddress != null ? remoteAddress.getAddress().getHostAddress() : "unknown";
    }
    
    private String hashIp(String ip) {
        // Simple hash for privacy
        if (ip == null) return "unknown";
        return String.valueOf(ip.hashCode());
    }
    
    private String getCacheControl(HttpStatus status) {
        if (status == HttpStatus.MOVED_PERMANENTLY) {
            return "public, max-age=300"; // 5 minutes for 301
        }
        return "no-cache, no-store, must-revalidate"; // No cache for 302
    }
    
    private Mono<ServerResponse> handleNotFound(String shortCode) {
        log.debug("URL not found: {}", shortCode);
        return ServerResponse.notFound().build();
    }
    
    private Mono<ServerResponse> handleExpired(String shortCode) {
        log.debug("URL expired: {}", shortCode);
        return ServerResponse.status(HttpStatus.GONE).build();
    }
    
    private Mono<ServerResponse> handleDeactivated(String shortCode) {
        log.debug("URL deactivated: {}", shortCode);
        return ServerResponse.status(HttpStatus.GONE).build();
    }
}
