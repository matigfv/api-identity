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

    // Proyecta solo el id: evita cargar (y tocar el proxy lazy de) el workspace para leer su id.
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

    // Las membresías se borran duro (leave/remove), así que el FK cascade no cubre este caso:
    // borra el default de ese usuario para ese workspace en todas las apps.
    @Modifying
    @Query("delete from DefaultWorkspace d where d.user.id = :userId and d.workspace.id = :workspaceId")
    int deleteByUserIdAndWorkspaceId(Long userId, Long workspaceId);
}
