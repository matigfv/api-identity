package com.api.identity.dto.admin;

import com.api.identity.domain.users.UserRole;
import com.api.identity.domain.users.UserType;
import com.api.identity.domain.workspaces.WorkspaceRole;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public record AdminUserSummaryDTO(
        Long id,
        String email,
        String givenName,
        String familyName,
        UserType userType,
        Set<UserRole> userRoles,
        LocalDateTime createdAt,
        List<WorkspaceMembershipSummary> workspaces,
        List<OnboardingSummary> onboarding) implements Serializable {

    public record WorkspaceMembershipSummary(
            Long workspaceId,
            String workspaceName,
            WorkspaceRole role,
            LocalDateTime joinedAt) implements Serializable {
    }

    public record OnboardingSummary(
            String api,
            boolean isFirstLogin,
            boolean hasSeenTour) implements Serializable {
    }
}
