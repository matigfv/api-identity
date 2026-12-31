package com.api.identity.application.oidc;

import com.api.identity.domain.oidc.OidcConfig;
import com.api.identity.domain.oidc.OidcConfigRepository;
import com.api.identity.dto.oidc.OidcSettings;
import com.api.identity.shared.exception.BusinessException;
import com.api.identity.shared.exception.PermissionDeniedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
public class OidcSettingsService {

    private static final String DEFAULT_ROLES_CLAIM = "realm_access.roles";
    private static final String DEFAULT_SCOPE = "openid profile email";

    private final OidcConfigRepository repository;
    private volatile OidcSettings cached;
    private String setupToken;

    public OidcSettingsService(OidcConfigRepository repository) {
        this.repository = repository;
    }

    public OidcSettings effective() {
        var current = cached;
        if (current == null) {
            current = resolve();
            cached = current;
        }
        return current;
    }

    public synchronized void save(OidcSettings settings) {
        requireUrl(settings.issuerUrl());
        if (!text(settings.jwksUrl()).isEmpty()) {
            requireUrl(settings.jwksUrl());
        }
        requireReachable(settings);
        var clients = settings.clients() == null ? new HashMap<String, String>() : new HashMap<>(settings.clients());
        repository.save(new OidcConfig(OidcConfig.SINGLETON_ID, settings.issuerUrl(), settings.jwksUrl(),
                settings.rolesClaim(), settings.scope(), clients));
        cached = null;
        setupToken = null;
    }

    public synchronized void setup(String token, OidcSettings settings) {
        if (setupToken == null || configured()
                || !MessageDigest.isEqual(setupToken.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            throw new PermissionDeniedException("Setup is closed or the token is wrong");
        }
        save(settings);
    }

    @EventListener(ApplicationReadyEvent.class)
    public synchronized void openSetup() {
        if (!configured()) {
            setupToken = UUID.randomUUID().toString();
            log.warn("No OIDC configuration found. Setup token: {}", setupToken);
        }
    }

    private boolean configured() {
        return !effective().issuerUrl().isBlank();
    }

    private OidcSettings resolve() {
        var stored = repository.find().orElse(null);
        if (stored == null) {
            return new OidcSettings("", "", DEFAULT_ROLES_CLAIM, DEFAULT_SCOPE, Map.of());
        }
        return new OidcSettings(stored.getIssuerUrl(), text(stored.getJwksUrl()),
                first(stored.getRolesClaim(), DEFAULT_ROLES_CLAIM), first(stored.getScope(), DEFAULT_SCOPE),
                Map.copyOf(stored.getClients()));
    }

    private static void requireUrl(String url) {
        try {
            if (URI.create(url).getAuthority() != null) {
                return;
            }
        } catch (IllegalArgumentException e) {
            log.debug("Invalid URL {}", url, e);
        }
        throw new BusinessException("Invalid URL: " + url);
    }

    private void requireReachable(OidcSettings settings) {
        if (!text(settings.jwksUrl()).isEmpty()) {
            return;
        }
        try {
            NimbusJwtDecoder.withIssuerLocation(settings.issuerUrl()).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        } catch (RuntimeException e) {
            throw new BusinessException("Cannot read the OIDC discovery document of " + settings.issuerUrl());
        }
    }

    private static String first(String value, String fallback) {
        return text(value).isEmpty() ? fallback : value;
    }

    private static String text(String value) {
        return value == null ? "" : value.trim();
    }
}
