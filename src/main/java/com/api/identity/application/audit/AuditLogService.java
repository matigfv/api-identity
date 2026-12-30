package com.api.identity.application.audit;

import com.api.identity.domain.audit.AuditLog;
import com.api.identity.domain.users.User;
import com.api.identity.domain.workspaces.Workspace;
import com.api.identity.domain.audit.AuditAction;
import com.api.identity.domain.workspaces.WorkspaceRole;
import com.api.identity.dto.audit.AuditLogDTO;
import com.api.identity.domain.audit.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final AuditLogMapper auditLogMapper;

    @Transactional
    public void record(Workspace workspace, AuditAction action, User actor, User targetUser) {
        record(workspace, action, actor, targetUser, null);
    }

    @Transactional
    public void record(Workspace workspace, AuditAction action, User actor, User targetUser, WorkspaceRole newRole) {
        auditLogRepository.save(AuditLog.builder()
                .workspace(workspace)
                .action(action)
                .actor(actor)
                .targetUser(targetUser)
                .newRole(newRole)
                .build());
    }

    @Transactional
    public void recordRename(Workspace workspace, User actor, String previousName, String newName) {
        auditLogRepository.save(AuditLog.builder()
                .workspace(workspace)
                .action(AuditAction.WORKSPACE_RENAMED)
                .actor(actor)
                .previousName(previousName)
                .newName(newName)
                .build());
    }

    @Transactional(readOnly = true)
    public List<AuditLogDTO> getByWorkspace(Long workspaceId) {
        return auditLogMapper.toDTO(auditLogRepository.findByWorkspaceIdOrderByCreatedAtDesc(workspaceId));
    }
}
