package com.api.identity.dto.apikeys;

public record ApiKeyIdentity(Long id, Long workspaceId, String app, String name, Long createdBy) {
}
