package com.api.identity.infrastructure.oidc;

import com.api.identity.domain.oidc.OidcConfig;
import com.api.identity.domain.oidc.OidcConfigRepository;
import com.api.identity.infrastructure.oidc.datasource.jpa.OidcConfigJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JpaOidcConfigRepository implements OidcConfigRepository {

    private final OidcConfigJpaRepository jpa;

    @Override
    public Optional<OidcConfig> find() {
        return this.jpa.findById(OidcConfig.SINGLETON_ID);
    }

    @Override
    public void save(OidcConfig config) {
        this.jpa.save(config);
    }
}
