package com.api.identity.records.audit;

import com.api.identity.enums.AuditAction;
import com.api.identity.enums.WorkspaceRole;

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
