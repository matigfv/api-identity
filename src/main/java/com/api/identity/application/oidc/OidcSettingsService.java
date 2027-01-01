package com.api.identity.application.oidc;

import com.api.identity.domain.oidc.OidcConfig;
import com.api.identity.domain.oidc.OidcConfigRepository;
import com.api.identity.dto.oidc.OidcSettings;
import com.api.identity.shared.exception.BusinessException;
import com.api.identity.shared.exception.PermissionDeniedException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.ParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
public class OidcSettingsService {

    private static final String DEFAULT_ROLES_CLAIM = "realm_access.roles";
    private static final String DEFAULT_SCOPE = "openid profile email";
    private static final int MAX_APP_LENGTH = 64;
    private static final int JWKS_TIMEOUT_MS = 5_000;
    private static final int JWKS_MAX_BYTES = 100_000;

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
        if (StringUtils.isNotBlank(settings.jwksUrl())) {
            requireUrl(settings.jwksUrl());
        }
        requireReachable(settings);
        var clients = settings.clients() == null ? new HashMap<String, String>() : new HashMap<>(settings.clients());
        repository.save(new OidcConfig(OidcConfig.SINGLETON_ID, settings.issuerUrl(), settings.jwksUrl(),
                settings.rolesClaim(), settings.scope(), clients));
        cached = null;
        setupToken = null;
    }

    public synchronized void putClient(String app, String clientId) {
        if (!configured()) {
            throw new BusinessException("OIDC is not configured yet");
        }
        if (StringUtils.isBlank(app) || app.length() > MAX_APP_LENGTH) {
            throw new BusinessException("Invalid app name");
        }
        var current = effective();
        var clients = new HashMap<>(current.clients());
        clients.put(app, clientId);
        repository.save(new OidcConfig(OidcConfig.SINGLETON_ID, current.issuerUrl(), current.jwksUrl(),
                current.rolesClaim(), current.scope(), clients));
        cached = null;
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
        return new OidcSettings(stored.getIssuerUrl(), StringUtils.trimToEmpty(stored.getJwksUrl()),
                StringUtils.defaultIfBlank(stored.getRolesClaim(), DEFAULT_ROLES_CLAIM),
                StringUtils.defaultIfBlank(stored.getScope(), DEFAULT_SCOPE),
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
        if (StringUtils.isNotBlank(settings.jwksUrl())) {
            requireSigningKeys(settings.jwksUrl());
            return;
        }
        try {
            NimbusJwtDecoder.withIssuerLocation(settings.issuerUrl()).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        } catch (RuntimeException e) {
            throw new BusinessException("Cannot read the OIDC discovery document of " + settings.issuerUrl());
        }
    }

    private void requireSigningKeys(String jwksUrl) {
        try {
            var url = URI.create(jwksUrl).toURL();
            var keys = JWKSet.load(url, JWKS_TIMEOUT_MS, JWKS_TIMEOUT_MS, JWKS_MAX_BYTES).getKeys();
            if (keys.stream().anyMatch(key -> KeyType.RSA.equals(key.getKeyType()))) {
                return;
            }
        } catch (IOException | ParseException | IllegalArgumentException e) {
            log.debug("Cannot read the JWKS of {}", jwksUrl, e);
        }
        throw new BusinessException("Cannot read RSA signing keys from " + jwksUrl);
    }
}
