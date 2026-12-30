package com.api.identity.infrastructure.workspaces;

import com.api.identity.domain.workspaces.WorkspaceMember;
import com.api.identity.domain.workspaces.WorkspaceMemberRepository;
import com.api.identity.domain.workspaces.WorkspaceRole;
import com.api.identity.infrastructure.workspaces.datasource.jpa.WorkspaceMemberJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaWorkspaceMemberRepository implements WorkspaceMemberRepository {

    private final WorkspaceMemberJpaRepository jpa;

    @Override
    public void delete(WorkspaceMember entity) {
        this.jpa.delete(entity);
    }

    @Override
    public boolean existsByWorkspaceIdAndUserId(Long workspaceId, Long userId) {
        return this.jpa.existsByWorkspaceIdAndUserId(workspaceId, userId);
    }

    @Override
    public List<WorkspaceMember> findAllActiveWithWorkspaceAndUser() {
        return this.jpa.findAllActiveWithWorkspaceAndUser();
    }

    @Override
    public List<WorkspaceMember> findByWorkspaceId(Long workspaceId) {
        return this.jpa.findByWorkspaceId(workspaceId);
    }

    @Override
    public Optional<WorkspaceMember> findByWorkspaceIdAndRole(Long workspaceId, WorkspaceRole role) {
        return this.jpa.findByWorkspaceIdAndRole(workspaceId, role);
    }

    @Override
    public Optional<WorkspaceMember> findByWorkspaceIdAndUserId(Long workspaceId, Long userId) {
        return this.jpa.findByWorkspaceIdAndUserId(workspaceId, userId);
    }

    @Override
    public List<WorkspaceMember> findByWorkspaceOwnerOrMember(Long userId) {
        return this.jpa.findByWorkspaceOwnerOrMember(userId);
    }

    @Override
    public WorkspaceMember save(WorkspaceMember entity) {
        return this.jpa.save(entity);
    }
}
