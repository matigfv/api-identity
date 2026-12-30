package com.api.identity.infrastructure.apikeys;

import com.api.identity.domain.apikeys.ApiKey;
import com.api.identity.domain.apikeys.ApiKeyRepository;
import com.api.identity.infrastructure.apikeys.datasource.jpa.ApiKeyJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaApiKeyRepository implements ApiKeyRepository {

    private final ApiKeyJpaRepository jpa;

    @Override
    public Optional<ApiKey> findById(Long id) {
        return this.jpa.findById(id);
    }

    @Override
    public Optional<ApiKey> findByKeyHashAndRevokedAtIsNull(String keyHash) {
        return this.jpa.findByKeyHashAndRevokedAtIsNull(keyHash);
    }

    @Override
    public List<ApiKey> findByWorkspaceIdAndApiNameAndRevokedAtIsNullOrderByCreatedAt(Long workspaceId, String apiName) {
        return this.jpa.findByWorkspaceIdAndApiNameAndRevokedAtIsNullOrderByCreatedAt(workspaceId, apiName);
    }

    @Override
    public ApiKey save(ApiKey entity) {
        return this.jpa.save(entity);
    }
}
