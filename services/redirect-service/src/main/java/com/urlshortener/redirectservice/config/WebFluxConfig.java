package com.urlshortener.redirectservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.urlshortener.redirectservice.handler.RedirectHandler;
import com.urlshortener.security.useragent.UserAgentParser;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.GET;

/**
 * WebFlux router configuration.
 */
@Configuration
public class WebFluxConfig {
    
    @Bean
    public RouterFunction<ServerResponse> redirectRoute(RedirectHandler redirectHandler) {
        return RouterFunctions.route(GET("/{shortCode}"), redirectHandler);
    }
    
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }
    
    @Bean
    public UserAgentParser userAgentParser() {
        return new UserAgentParser();
    }
}
