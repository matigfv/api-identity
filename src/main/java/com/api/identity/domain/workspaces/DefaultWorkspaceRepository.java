package com.api.identity.domain.workspaces;

import java.util.List;
import java.util.Optional;

public interface DefaultWorkspaceRepository {

    int deleteByUserIdAndWorkspaceId(Long userId, Long workspaceId);

    Optional<DefaultWorkspace> findByUserIdAndApiName(Long userId, String api);

    List<DefaultWorkspaceDTO> findDefaultsByUserId(Long userId);

    List<DefaultWorkspaceDTO> findDefaultsByUserIdAndApiName(Long userId, String api);

    Optional<Long> findWorkspaceIdByUserIdAndApiName(Long userId, String api);

    DefaultWorkspace save(DefaultWorkspace entity);
}
