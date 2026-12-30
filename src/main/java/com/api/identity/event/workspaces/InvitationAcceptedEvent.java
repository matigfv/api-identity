package com.api.identity.event.workspaces;

import java.time.LocalDateTime;

public record InvitationAcceptedEvent(
        Long invitationId,
        Long workspaceId,
        String workspaceName,
        String acceptedByEmail,
        LocalDateTime acceptedAt,
        String correlationId) {
}
