package com.api.identity.event.workspaces;

import java.time.LocalDateTime;

public record MemberRemovedEvent(
        Long workspaceId,
        String workspaceName,
        String removedByEmail,
        String removedUserEmail,
        LocalDateTime removedAt,
        String correlationId) {
}
