package com.api.identity.domain.audit;

import java.util.List;

public interface AuditLogRepository {

    List<AuditLog> findByWorkspaceIdOrderByCreatedAtDesc(Long workspaceId);

    AuditLog save(AuditLog entity);
}
