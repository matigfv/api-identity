package com.api.identity.records.workspaces;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameWorkspaceDTO(
        @NotBlank(message = "El nombre del workspace es requerido")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String name) {
}
