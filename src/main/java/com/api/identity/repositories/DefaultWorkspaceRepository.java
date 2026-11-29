package com.api.identity.repositories;

import com.api.identity.entities.DefaultWorkspace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DefaultWorkspaceRepository extends JpaRepository<DefaultWorkspace, Long> {
    Optional<DefaultWorkspace> findByUserIdAndApiName(Long userId, String api);

    // Proyecta solo el id: evita cargar (y tocar el proxy lazy de) el workspace para leer su id.
    @Query("""
            select d.workspace.id from DefaultWorkspace d
            where d.user.id = :userId and d.api.name = :api
            """)
    Optional<Long> findWorkspaceIdByUserIdAndApiName(Long userId, String api);
}
