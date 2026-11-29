package com.api.identity.records.workspaces;

/** Workspace por defecto del usuario autenticado para una app (api). */
public record DefaultWorkspaceDTO(String api, Long workspaceId) {
}
