package com.api.identity.infrastructure.audit;

import com.api.identity.domain.audit.AuditLog;
import com.api.identity.domain.audit.AuditLogRepository;
import com.api.identity.infrastructure.audit.datasource.jpa.AuditLogJpaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaAuditLogRepository implements AuditLogRepository {

    private final AuditLogJpaRepository jpa;

    @Override
    public List<AuditLog> findByWorkspaceIdOrderByCreatedAtDesc(Long workspaceId) {
        return this.jpa.findByWorkspaceIdOrderByCreatedAtDesc(workspaceId);
    }

    @Override
    public AuditLog save(AuditLog entity) {
        return this.jpa.save(entity);
    }
}
