package com.api.identity.dto.onboarding;

import com.api.identity.dto.users.UserToAdd;
import com.api.identity.dto.workspaces.AddWorkspaceRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OnboardingStartRequest(
        @NotNull @Valid UserToAdd user,
        @NotEmpty List<@Valid AddWorkspaceRecord> workspaces) {
}
