package com.api.identity.domain.apikeys;

import java.util.List;
import java.util.Optional;

public interface ApiKeyRepository {

    Optional<ApiKey> findById(Long id);

    Optional<ApiKey> findByKeyHashAndRevokedAtIsNull(String keyHash);

    List<ApiKey> findByWorkspaceIdAndApiNameAndRevokedAtIsNullOrderByCreatedAt(Long workspaceId, String apiName);

    ApiKey save(ApiKey entity);
}
