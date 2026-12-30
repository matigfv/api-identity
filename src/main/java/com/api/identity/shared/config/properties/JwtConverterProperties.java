package com.api.identity.shared.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jwt.auth.converter")
public record JwtConverterProperties(String principleAttribute, String rolesClaim) {
}
