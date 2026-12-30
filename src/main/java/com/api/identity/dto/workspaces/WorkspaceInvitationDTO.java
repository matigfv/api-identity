package com.api.identity.dto.workspaces;

import com.api.identity.domain.workspaces.InvitationStatus;
import com.api.identity.domain.workspaces.WorkspaceRole;

import java.io.Serializable;
import java.time.LocalDateTime;

public record WorkspaceInvitationDTO(
        Long id,
        Long workspaceId,
        String workspaceName,
        String invitedByEmail,
        InvitationStatus status,
        WorkspaceRole role,
        LocalDateTime createdAt,
        LocalDateTime expiresAt,
        boolean expired) implements Serializable {
}
