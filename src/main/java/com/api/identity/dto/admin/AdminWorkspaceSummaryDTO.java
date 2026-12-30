package com.api.identity.dto.admin;

import com.api.identity.domain.workspaces.WorkspaceRole;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

public record AdminWorkspaceSummaryDTO(
        Long id,
        String name,
        LocalDateTime createdAt,
        List<MemberSummary> members) implements Serializable {

    public record MemberSummary(
            Long userId,
            String email,
            String givenName,
            String familyName,
            WorkspaceRole role,
            LocalDateTime joinedAt) implements Serializable {
    }
}
