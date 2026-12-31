package com.api.identity.application.onboarding;

import org.springframework.transaction.annotation.Isolation;
import com.api.identity.domain.users.User;
import com.api.identity.domain.users.UserRole;
import com.api.identity.shared.exception.EntityNotFoundException;
import com.api.identity.shared.exception.PermissionDeniedException;
import com.api.identity.dto.onboarding.OnboardingStartRequest;
import com.api.identity.dto.onboarding.OnboardingStartResponse;
import com.api.identity.domain.onboarding.OnboardingDoneRepository;
import com.api.identity.domain.users.UserRepository;
import com.api.identity.shared.security.SecurityUtils;
import com.api.identity.application.users.UserAddService;
import com.api.identity.application.users.UserService;
import com.api.identity.application.workspaces.WorkspaceAddService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class OnboardingService {
    private final OnboardingDoneRepository onboardingDoneRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final UserAddService userAddService;
    private final WorkspaceAddService workspaceAddService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OnboardingStartResponse start(OnboardingStartRequest request, String api) {
        var user = userAddService.createLogInUser(request.user(), api);
        var workspaces = workspaceAddService.createMissingWorkspaces(request.workspaces());
        return new OnboardingStartResponse(user, workspaces);
    }

    @Transactional
    public void markTourAsSeen(String api) {
        String email = SecurityUtils.currentEmail();

        int updated = onboardingDoneRepository.markTourAsSeen(email, api);
        if (updated == 0) {
            throw new EntityNotFoundException("No existe onboarding para el usuario '%s' y la API '%s'".formatted(email, api));
        }
    }

    @Transactional
    public void changeUserFirstLoginStatus(Long userId) {
        User authenticatedUser = userService.getAuthenticatedUser();
        boolean isAdmin = authenticatedUser.getUserRoles().contains(UserRole.ROLE_ADMIN);

        if (!isAdmin && !authenticatedUser.getId().equals(userId)) {
            throw new PermissionDeniedException("No podés modificar el first-login de otro usuario");
        }

        userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Usuario inexistente"));

        onboardingDoneRepository.markFirstLoginAsDone(userId);
    }
}
