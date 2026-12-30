package com.api.identity.dto.admin;

import java.io.Serializable;

public record AdminSummaryDTO(
        long totalUsers,
        long totalWorkspaces,
        long workspacesCreatedThisMonth,
        long pendingInvitations) implements Serializable {
}
