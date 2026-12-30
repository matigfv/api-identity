package com.api.identity.application.apikeys;

import com.api.identity.shared.exception.PermissionDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class SourceServiceResolver {

    private static final String APP_CLAIM = "app";

    public String resolve(Jwt jwt) {
        String app = jwt.getClaimAsString(APP_CLAIM);

        if (app == null) {
            throw new PermissionDeniedException("Falta el claim '%s' en el token".formatted(APP_CLAIM));
        }

        return app;
    }
}
