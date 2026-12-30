package com.api.identity.event.workspaces;

import java.time.LocalDateTime;

/**
 * Published to RabbitMQ (see {@link com.api.identity.shared.config.RabbitConfig}) when a member is
 * removed from a workspace (kicked, not a voluntary leave), so sibling services (api-movements,
 * api-keep) know someone just lost access to a shared workspace.
 */
public record MemberRemovedEvent(
        Long workspaceId,
        String workspaceName,
        String removedByEmail,
        String removedUserEmail,
        LocalDateTime removedAt,
        String correlationId) {
}
