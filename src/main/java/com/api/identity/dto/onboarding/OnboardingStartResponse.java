package com.api.identity.dto.onboarding;

import com.api.identity.dto.users.UserMe;
import com.api.identity.dto.workspaces.WorkspaceAdded;

import java.util.List;

public record OnboardingStartResponse(UserMe user, List<WorkspaceAdded> workspaces) {
}
