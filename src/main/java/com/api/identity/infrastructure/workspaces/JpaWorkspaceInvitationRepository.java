package com.api.identity.infrastructure.workspaces;

import com.api.identity.domain.workspaces.InvitationStatus;
import com.api.identity.domain.workspaces.WorkspaceInvitation;
import com.api.identity.domain.workspaces.WorkspaceInvitationRepository;
import com.api.identity.infrastructure.workspaces.datasource.jpa.WorkspaceInvitationJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaWorkspaceInvitationRepository implements WorkspaceInvitationRepository {

    private final WorkspaceInvitationJpaRepository jpa;

    @Override
    public long countByStatus(InvitationStatus status) {
        return this.jpa.countByStatus(status);
    }

    @Override
    public Optional<WorkspaceInvitation> findById(Long id) {
        return this.jpa.findById(id);
    }

    @Override
    public List<WorkspaceInvitation> findByInvitedByIdOrderByCreatedAtDesc(Long invitedById) {
        return this.jpa.findByInvitedByIdOrderByCreatedAtDesc(invitedById);
    }

    @Override
    public List<WorkspaceInvitation> findByInvitedUserIdAndStatus(Long invitedUserId, InvitationStatus status) {
        return this.jpa.findByInvitedUserIdAndStatus(invitedUserId, status);
    }

    @Override
    public Optional<WorkspaceInvitation> findByWorkspaceIdAndStatusAndInvitedUserId(Long workspaceId, InvitationStatus status, Long invitedUserId) {
        return this.jpa.findByWorkspaceIdAndStatusAndInvitedUserId(workspaceId, status, invitedUserId);
    }

    @Override
    public WorkspaceInvitation save(WorkspaceInvitation entity) {
        return this.jpa.save(entity);
    }
}
