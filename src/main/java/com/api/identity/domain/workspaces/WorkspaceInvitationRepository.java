package com.api.identity.domain.workspaces;

import java.util.List;
import java.util.Optional;

public interface WorkspaceInvitationRepository {

    long countByStatus(InvitationStatus status);

    Optional<WorkspaceInvitation> findById(Long id);

    List<WorkspaceInvitation> findByInvitedByIdOrderByCreatedAtDesc(Long invitedById);

    List<WorkspaceInvitation> findByInvitedUserIdAndStatus(Long invitedUserId, InvitationStatus status);

    Optional<WorkspaceInvitation> findByWorkspaceIdAndStatusAndInvitedUserId(Long workspaceId, InvitationStatus status, Long invitedUserId);

    WorkspaceInvitation save(WorkspaceInvitation entity);
}
