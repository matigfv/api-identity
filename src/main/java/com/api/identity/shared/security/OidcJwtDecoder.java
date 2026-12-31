package com.api.identity.shared.security;

import com.api.identity.application.oidc.OidcSettingsService;
import com.api.identity.dto.oidc.OidcSettings;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OidcJwtDecoder implements JwtDecoder {

    private final OidcSettingsService settingsService;
    private volatile Built built;

    private record Built(OidcSettings source, JwtDecoder decoder) {
    }

    @Override
    public Jwt decode(@NonNull String token) {
        var settings = settingsService.effective();
        if (settings.issuerUrl().isBlank()) {
            throw new BadJwtException("OIDC is not configured");
        }
        var current = built;
        if (current == null || !current.source().equals(settings)) {
            current = new Built(settings, build(settings));
            built = current;
        }
        return current.decoder().decode(token);
    }

    private JwtDecoder build(OidcSettings settings) {
        var builder = settings.jwksUrl().isBlank()
                ? NimbusJwtDecoder.withIssuerLocation(settings.issuerUrl())
                : NimbusJwtDecoder.withJwkSetUri(settings.jwksUrl());
        var decoder = builder.jwsAlgorithm(SignatureAlgorithm.RS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(settings.issuerUrl()));
        return decoder;
    }
}
