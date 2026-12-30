package com.api.identity.dto.workspaces;

import com.api.identity.domain.workspaces.WorkspaceRole;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

public record WorkspaceMemberDTO(
        Long id,
        Long workspaceId,
        String workspaceName,
        Metadata metadata) implements Serializable {

    public record Metadata(
            List<MemberDetail> memberDetails,
            WorkspaceRole role,
            LocalDateTime joinedAt,
            boolean isDefault) implements Serializable {
    }

    public record MemberDetail(Long userId, String email, WorkspaceRole role) implements Serializable {
    }
}
