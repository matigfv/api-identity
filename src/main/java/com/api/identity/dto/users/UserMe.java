package com.api.identity.dto.users;

import com.api.identity.domain.workspaces.WorkspaceRole;
import lombok.Builder;

import java.util.List;

@Builder(toBuilder = true)
public record UserMe(
        Long id,
        String email,
        String givenName,
        String familyName,
        String userType,
        Metadata metadata
) {
    @Builder(toBuilder = true)
    public record Metadata(
            boolean isFirstLogin,
            boolean hasSeenTour,
            List<String> userRole,
            WorkspaceRole workspaceRole,
            Long defaultWorkspaceId
    ) { }
}
