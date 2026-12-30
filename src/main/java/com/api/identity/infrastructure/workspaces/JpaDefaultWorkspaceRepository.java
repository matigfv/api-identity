package com.api.identity.infrastructure.workspaces;

import com.api.identity.domain.workspaces.DefaultWorkspace;
import com.api.identity.domain.workspaces.DefaultWorkspaceDTO;
import com.api.identity.domain.workspaces.DefaultWorkspaceRepository;
import com.api.identity.infrastructure.workspaces.datasource.jpa.DefaultWorkspaceJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaDefaultWorkspaceRepository implements DefaultWorkspaceRepository {

    private final DefaultWorkspaceJpaRepository jpa;

    @Override
    public int deleteByUserIdAndWorkspaceId(Long userId, Long workspaceId) {
        return this.jpa.deleteByUserIdAndWorkspaceId(userId, workspaceId);
    }

    @Override
    public Optional<DefaultWorkspace> findByUserIdAndApiName(Long userId, String api) {
        return this.jpa.findByUserIdAndApiName(userId, api);
    }

    @Override
    public List<DefaultWorkspaceDTO> findDefaultsByUserId(Long userId) {
        return this.jpa.findDefaultsByUserId(userId);
    }

    @Override
    public List<DefaultWorkspaceDTO> findDefaultsByUserIdAndApiName(Long userId, String api) {
        return this.jpa.findDefaultsByUserIdAndApiName(userId, api);
    }

    @Override
    public Optional<Long> findWorkspaceIdByUserIdAndApiName(Long userId, String api) {
        return this.jpa.findWorkspaceIdByUserIdAndApiName(userId, api);
    }

    @Override
    public DefaultWorkspace save(DefaultWorkspace entity) {
        return this.jpa.save(entity);
    }
}
