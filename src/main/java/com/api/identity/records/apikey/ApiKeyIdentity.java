package com.api.identity.records.apikey;

public record ApiKeyIdentity(Long id, Long workspaceId, String app, String name, Long createdBy) {
}
