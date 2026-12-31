package com.api.identity.infrastructure.oidc.datasource.jpa;

import com.api.identity.domain.oidc.OidcConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OidcConfigJpaRepository extends JpaRepository<OidcConfig, Long> {
}
