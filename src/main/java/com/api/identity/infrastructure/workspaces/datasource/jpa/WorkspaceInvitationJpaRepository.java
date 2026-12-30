package com.api.identity.infrastructure.workspaces.datasource.jpa;

import com.api.identity.domain.workspaces.WorkspaceInvitation;
import com.api.identity.domain.workspaces.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WorkspaceInvitationJpaRepository extends JpaRepository<WorkspaceInvitation, Long> {

    List<WorkspaceInvitation> findByInvitedUserIdAndStatus(Long invitedUserId, InvitationStatus status);

    Optional<WorkspaceInvitation> findByWorkspaceIdAndStatusAndInvitedUserId(
            Long workspaceId, InvitationStatus status, Long invitedUserId);

    List<WorkspaceInvitation> findByInvitedByIdOrderByCreatedAtDesc(Long invitedById);

    long countByStatus(InvitationStatus status);

}
