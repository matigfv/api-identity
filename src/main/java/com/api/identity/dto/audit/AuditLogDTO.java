package com.api.identity.dto.audit;

import com.api.identity.domain.audit.AuditAction;
import com.api.identity.domain.workspaces.WorkspaceRole;

import java.io.Serializable;
import java.time.LocalDateTime;

public record AuditLogDTO(
        Long id,
        AuditAction action,
        String actorEmail,
        String targetEmail,
        LocalDateTime createdAt,
        WorkspaceRole newRole,
        String previousName,
        String newName) implements Serializable {
}
