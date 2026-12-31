package com.api.identity.domain.oidc;

import java.util.Optional;

public interface OidcConfigRepository {

    Optional<OidcConfig> find();

    void save(OidcConfig config);
}
