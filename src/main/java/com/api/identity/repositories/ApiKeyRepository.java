package com.api.identity.repositories;

import com.api.identity.entities.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {

    Optional<ApiKey> findByKeyHashAndRevokedAtIsNull(String keyHash);

    List<ApiKey> findByWorkspaceIdAndApiNameAndRevokedAtIsNullOrderByCreatedAt(Long workspaceId, String apiName);
}
