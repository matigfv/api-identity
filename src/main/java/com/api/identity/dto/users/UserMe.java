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
            /** The caller's role in the workspace passed as {@code ?workspaceId=} — null if no
             * workspaceId was given, or if the caller isn't a member of that workspace. Distinct
             * from {@code userRole}, which is the global suite-wide role (ADMIN/FAMILY/GUEST). */
            WorkspaceRole workspaceRole,
            /** The workspace the caller chose as default for the calling app (JWT {@code app} claim)
             * — null if none was chosen. Always null on user lookups that aren't "me". */
            Long defaultWorkspaceId
    ) { }
}
