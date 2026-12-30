package com.api.identity.application.admin;

import com.api.identity.domain.onboarding.OnboardingDone;
import com.api.identity.domain.users.User;
import com.api.identity.domain.workspaces.WorkspaceMember;
import com.api.identity.dto.admin.AdminUserSummaryDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AdminUserMapper {

    // Set.copyOf fuerza la lectura de la colección lazy (userRoles es @ElementCollection LAZY)
    // acá adentro, mientras la transacción del caller todavía tiene sesión abierta — sin esto,
    // el Set queda como referencia al PersistentSet de Hibernate sin materializar, y Jackson
    // revienta con LazyInitializationException al serializar la respuesta (eso ocurre después
    // de que el método @Transactional ya devolvió y la sesión se cerró).
    @Mapping(target = "userRoles", expression = "java(java.util.Set.copyOf(user.getUserRoles()))")
    @Mapping(target = "workspaces", source = "workspaces")
    @Mapping(target = "onboarding", source = "onboarding")
    AdminUserSummaryDTO toAdminUserSummaryDTO(
            User user,
            List<AdminUserSummaryDTO.WorkspaceMembershipSummary> workspaces,
            List<AdminUserSummaryDTO.OnboardingSummary> onboarding);

    @Mapping(target = "workspaceId", source = "workspace.id")
    @Mapping(target = "workspaceName", source = "workspace.name")
    AdminUserSummaryDTO.WorkspaceMembershipSummary toWorkspaceMembershipSummary(WorkspaceMember member);

    List<AdminUserSummaryDTO.WorkspaceMembershipSummary> toWorkspaceMembershipSummaries(List<WorkspaceMember> members);

    @Mapping(target = "api", source = "api.name")
    AdminUserSummaryDTO.OnboardingSummary toOnboardingSummary(OnboardingDone onboardingDone);

    List<AdminUserSummaryDTO.OnboardingSummary> toOnboardingSummaries(List<OnboardingDone> onboardingDone);
}
