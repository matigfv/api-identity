package com.api.identity.dto.workspaces;

import com.api.identity.domain.workspaces.WorkspaceRole;
import jakarta.validation.constraints.NotNull;

public record ChangeMemberRoleDTO(
        @NotNull(message = "El nuevo rol es requerido")
        WorkspaceRole newRole) {
}
