package com.api.identity.infrastructure.apikeys.datasource.jpa;

import com.api.identity.domain.apikeys.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApiKeyJpaRepository extends JpaRepository<ApiKey, Long> {

    Optional<ApiKey> findByKeyHashAndRevokedAtIsNull(String keyHash);

    List<ApiKey> findByWorkspaceIdAndApiNameAndRevokedAtIsNullOrderByCreatedAt(Long workspaceId, String apiName);
}
