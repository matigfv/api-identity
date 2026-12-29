package com.api.identity.records.apikey;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateApiKeyRequest(@NotNull Long workspaceId, @NotBlank String app,
                                  @NotBlank @Size(max = 100) String name) {
}
