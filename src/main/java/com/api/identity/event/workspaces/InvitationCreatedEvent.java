package com.api.identity.event.workspaces;

import com.api.identity.domain.workspaces.WorkspaceRole;

import java.time.LocalDateTime;

public record InvitationCreatedEvent(
        Long invitationId,
        Long workspaceId,
        String workspaceName,
        String invitedByEmail,
        String invitedUserEmail,
        WorkspaceRole role,
        LocalDateTime createdAt,
        String correlationId) {
}
