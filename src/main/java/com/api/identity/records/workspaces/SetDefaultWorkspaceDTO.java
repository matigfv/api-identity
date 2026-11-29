package com.api.identity.records.workspaces;

import jakarta.validation.constraints.NotNull;

public record SetDefaultWorkspaceDTO(
        @NotNull(message = "El id del workspace es requerido")
        Long workspaceId) {
}
