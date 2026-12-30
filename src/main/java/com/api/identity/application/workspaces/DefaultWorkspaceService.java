package com.api.identity.application.workspaces;

import com.api.identity.domain.workspaces.DefaultWorkspace;
import com.api.identity.domain.workspaces.DefaultWorkspaceDTO;
import com.api.identity.domain.workspaces.DefaultWorkspaceRepository;
import com.api.identity.domain.workspaces.WorkspaceRepository;
import com.api.identity.application.apikeys.ApiService;
import com.api.identity.application.users.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Workspace por defecto del usuario autenticado, por app llamadora (api). */
@Service
@Slf4j
@RequiredArgsConstructor
public class DefaultWorkspaceService {

    private final DefaultWorkspaceRepository defaultWorkspaceRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipService workspaceMembershipService;
    private final ApiService apiService;
    private final UserService userService;

    /** Defaults del usuario autenticado en cualquier app; con api no vacío, solo el de esa app. */
    @Transactional(readOnly = true)
    public List<DefaultWorkspaceDTO> getDefaults(String api) {
        var userId = userService.getAuthenticatedUser().getId();
        return StringUtils.isBlank(api)
                ? defaultWorkspaceRepository.findDefaultsByUserId(userId)
                : defaultWorkspaceRepository.findDefaultsByUserIdAndApiName(userId, api);
    }

    /** Upsert: una sola fila por (usuario, app). Falla con EntityNotFoundException si el usuario no
     * es miembro del workspace — no se puede dejar por defecto un workspace ajeno. */
    @Transactional
    public void setDefault(String api, Long workspaceId) {
        var user = userService.getAuthenticatedUser();
        workspaceMembershipService.verifyMembership(workspaceId, user.getId());

        var defaultWorkspace = defaultWorkspaceRepository.findByUserIdAndApiName(user.getId(), api)
                .orElseGet(() -> DefaultWorkspace.builder().user(user).api(apiService.getOrCreate(api)).build());
        defaultWorkspace.setWorkspace(workspaceRepository.getReferenceById(workspaceId));
        defaultWorkspaceRepository.save(defaultWorkspace);
        log.info("Usuario {} dejó el workspace {} por defecto para {}", user.getId(), workspaceId, api);
    }
}
