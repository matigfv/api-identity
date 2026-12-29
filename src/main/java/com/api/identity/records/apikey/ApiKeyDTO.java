package com.api.identity.records.apikey;

import java.time.LocalDateTime;

public record ApiKeyDTO(Long id, Long workspaceId, String app, String name, String prefix, LocalDateTime createdAt) {
}
