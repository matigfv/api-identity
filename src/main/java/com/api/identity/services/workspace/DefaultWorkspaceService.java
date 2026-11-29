package com.api.identity.services.workspace;

import com.api.identity.entities.DefaultWorkspace;
import com.api.identity.repositories.DefaultWorkspaceRepository;
import com.api.identity.repositories.WorkspaceRepository;
import com.api.identity.services.api.ApiService;
import com.api.identity.services.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    /** @return el id del workspace por defecto, o null si el usuario no eligió ninguno para esa app. */
    @Transactional(readOnly = true)
    public Long getDefaultWorkspaceId(Long userId, String api) {
        return defaultWorkspaceRepository.findByUserIdAndApiName(userId, api)
                .map(d -> d.getWorkspace().getId())
                .orElse(null);
    }
}
