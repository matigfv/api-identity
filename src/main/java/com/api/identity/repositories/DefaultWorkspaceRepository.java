package com.api.identity.repositories;

import com.api.identity.entities.DefaultWorkspace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DefaultWorkspaceRepository extends JpaRepository<DefaultWorkspace, Long> {
    Optional<DefaultWorkspace> findByUserIdAndApiName(Long userId, String api);
}
