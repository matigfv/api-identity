package com.api.identity.domain.workspaces;

import java.util.List;
import java.util.Optional;

public interface WorkspaceMemberRepository {

    void delete(WorkspaceMember entity);

    boolean existsByWorkspaceIdAndUserId(Long workspaceId, Long userId);

    List<WorkspaceMember> findAllActiveWithWorkspaceAndUser();

    List<WorkspaceMember> findByWorkspaceId(Long workspaceId);

    Optional<WorkspaceMember> findByWorkspaceIdAndRole(Long workspaceId, WorkspaceRole role);

    Optional<WorkspaceMember> findByWorkspaceIdAndUserId(Long workspaceId, Long userId);

    List<WorkspaceMember> findByWorkspaceOwnerOrMember(Long userId);

    WorkspaceMember save(WorkspaceMember entity);
}
