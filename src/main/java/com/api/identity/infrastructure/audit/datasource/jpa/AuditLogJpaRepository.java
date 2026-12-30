package com.api.identity.infrastructure.audit.datasource.jpa;

import com.api.identity.domain.audit.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogJpaRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByWorkspaceIdOrderByCreatedAtDesc(Long workspaceId);

}
