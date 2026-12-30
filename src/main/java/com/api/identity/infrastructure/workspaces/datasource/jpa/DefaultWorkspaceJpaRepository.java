package com.api.identity.infrastructure.workspaces.datasource.jpa;

import com.api.identity.domain.workspaces.DefaultWorkspace;
import com.api.identity.domain.workspaces.DefaultWorkspaceDTO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DefaultWorkspaceJpaRepository extends JpaRepository<DefaultWorkspace, Long> {
    Optional<DefaultWorkspace> findByUserIdAndApiName(Long userId, String api);

    @Query("""
            select d.workspace.id from DefaultWorkspace d
            where d.user.id = :userId and d.api.name = :api
            """)
    Optional<Long> findWorkspaceIdByUserIdAndApiName(Long userId, String api);

    @Query("""
            select new com.api.identity.domain.workspaces.DefaultWorkspaceDTO(d.api.name, d.workspace.id)
            from DefaultWorkspace d where d.user.id = :userId order by d.api.name
            """)
    List<DefaultWorkspaceDTO> findDefaultsByUserId(Long userId);

    @Query("""
            select new com.api.identity.domain.workspaces.DefaultWorkspaceDTO(d.api.name, d.workspace.id)
            from DefaultWorkspace d where d.user.id = :userId and d.api.name = :api order by d.api.name
            """)
    List<DefaultWorkspaceDTO> findDefaultsByUserIdAndApiName(Long userId, String api);

    @Modifying
    @Query("delete from DefaultWorkspace d where d.user.id = :userId and d.workspace.id = :workspaceId")
    int deleteByUserIdAndWorkspaceId(Long userId, Long workspaceId);
}
