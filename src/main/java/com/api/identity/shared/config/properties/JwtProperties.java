package com.api.identity.shared.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "spring.security.oauth2.resourceserver.jwt")
public record JwtProperties(String issuerUri, String jwkSetUri, String expectedIssuer) {
}
