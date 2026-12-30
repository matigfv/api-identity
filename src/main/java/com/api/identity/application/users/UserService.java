package com.api.identity.application.users;

import com.api.identity.domain.onboarding.OnboardingDone;
import com.api.identity.domain.users.User;
import com.api.identity.domain.workspaces.WorkspaceMember;
import com.api.identity.domain.users.UserType;
import com.api.identity.shared.exception.BusinessException;
import com.api.identity.shared.exception.EntityNotFoundException;
import com.api.identity.shared.exception.RateLimitExceededException;
import com.api.identity.application.admin.AdminUserMapper;
import com.api.identity.dto.admin.AdminUserSummaryDTO;
import com.api.identity.dto.users.UserLookupDTO;
import com.api.identity.dto.users.UserMe;
import com.api.identity.domain.workspaces.DefaultWorkspaceRepository;
import com.api.identity.domain.onboarding.OnboardingDoneRepository;
import com.api.identity.domain.users.UserRepository;
import com.api.identity.domain.workspaces.WorkspaceMemberRepository;
import com.api.identity.shared.security.SecurityUtils;
import com.api.identity.shared.ratelimit.RateLimiterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserService {

    private static final int MAX_LOOKUPS_PER_HOUR = 30;
    private static final Duration LOOKUP_RATE_LIMIT_WINDOW = Duration.ofHours(1);
    private static final int MAX_IDS_PER_REQUEST = 100;

    private final UserRepository userRepository;
    private final OnboardingDoneRepository onboardingDoneRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserMapper userMapper;
    private final AdminUserMapper adminUserMapper;
    private final RateLimiterService rateLimiterService;
    private final DefaultWorkspaceRepository defaultWorkspaceRepository;

    @Transactional(readOnly = true)
    public User getAuthenticatedUser() {
        String email = SecurityUtils.currentEmail();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("Usuario inexistente"));
    }

    public UserMe getMe(String api) {
        return getMe(api, null);
    }

    public UserMe getMe(String api, Long workspaceId) {
        String email = SecurityUtils.currentEmail();
        List<String> roles = SecurityUtils.currentRoles();

        var optionalUser = userRepository.findByEmail(email);

        if (optionalUser.isEmpty()) {
            log.warn("Usuario no encontrado {}", email);
            return UserMe.builder()
                    .email(email)
                    .metadata(UserMe.Metadata
                            .builder()
                            .isFirstLogin(true)
                            .hasSeenTour(false)
                            .userRole(roles)
                            .build())
                    .build();
        }

        var user = optionalUser.get();
        var onboarding = onboardingDoneRepository.findByUserEmailAndApiName(email, api);

        UserMe userMe = userMapper.toUserMe(
                user,
                onboarding.map(OnboardingDone::isFirstLogin).orElse(true),
                onboarding.map(OnboardingDone::isHasSeenTour).orElse(false),
                roles);

        var defaultWorkspaceId = defaultWorkspaceRepository.findWorkspaceIdByUserIdAndApiName(user.getId(), api)
                .orElse(null);
        var workspaceRole = workspaceId == null ? null
                : workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, user.getId())
                        .map(WorkspaceMember::getRole)
                        .orElse(null);

        return userMe.toBuilder()
                .metadata(userMe.metadata().toBuilder()
                        .defaultWorkspaceId(defaultWorkspaceId)
                        .workspaceRole(workspaceRole)
                        .build())
                .build();
    }

    @Transactional(readOnly = true)
    public List<UserMe> getUsersByIds(List<Long> ids) {
        if (ids.size() > MAX_IDS_PER_REQUEST) {
            throw new BusinessException("No se pueden pedir más de " + MAX_IDS_PER_REQUEST + " ids por llamada");
        }
        this.enforceLookupRateLimit();
        return userMapper.toUserMe(userRepository.findAllById(ids));
    }

    @Transactional
    public void changeUserType(UserType newUserType) {
        String email = SecurityUtils.currentEmail();

        int updated = userRepository.updateUserType(email, newUserType);
        if (updated == 0) {
            throw new EntityNotFoundException("Usuario inexistente");
        }
    }

    public List<User> getUserByEmail(List<String> emails) {
        return userRepository.findByEmail(emails);
    }

    @Transactional(readOnly = true)
    public List<AdminUserSummaryDTO> listAllUsersWithWorkspaces() {
        var membershipsByUserId = workspaceMemberRepository.findAllActiveWithWorkspaceAndUser().stream()
                .collect(Collectors.groupingBy(m -> m.getUser().getId()));
        var onboardingByUserId = onboardingDoneRepository.findAllWithUserAndApi().stream()
                .collect(Collectors.groupingBy(o -> o.getUser().getId()));

        return userRepository.findAll().stream()
                .map(user -> adminUserMapper.toAdminUserSummaryDTO(
                        user,
                        adminUserMapper.toWorkspaceMembershipSummaries(
                                membershipsByUserId.getOrDefault(user.getId(), Collections.emptyList())),
                        adminUserMapper.toOnboardingSummaries(
                                onboardingByUserId.getOrDefault(user.getId(), Collections.emptyList()))))
                .toList();
    }

    public UserLookupDTO lookupUserByEmail(String email) {
        this.enforceLookupRateLimit();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("No existe un usuario con email " + email));
        return new UserLookupDTO(user.getId(), user.getEmail());
    }

    private void enforceLookupRateLimit() {
        String callerEmail = SecurityUtils.currentEmail();

        boolean acquired = rateLimiterService.tryAcquire(
                "rate-limit:user-lookup:" + callerEmail, MAX_LOOKUPS_PER_HOUR, LOOKUP_RATE_LIMIT_WINDOW);
        if (!acquired) {
            throw new RateLimitExceededException("Demasiadas consultas. Probá de nuevo más tarde.");
        }
    }
}
