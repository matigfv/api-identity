package com.api.identity.infrastructure.workspaces;

import com.api.identity.domain.users.User;
import com.api.identity.domain.workspaces.Workspace;
import com.api.identity.domain.workspaces.WorkspaceRepository;
import com.api.identity.domain.workspaces.WorkspaceRole;
import com.api.identity.infrastructure.workspaces.datasource.jpa.WorkspaceJpaRepository;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaWorkspaceRepository implements WorkspaceRepository {

    private final WorkspaceJpaRepository jpa;

    @Override
    public long countByIsActiveTrueAndNameNotIgnoreCase(String name) {
        return this.jpa.countByIsActiveTrueAndNameNotIgnoreCase(name);
    }

    @Override
    public long countByIsActiveTrueAndNameNotIgnoreCaseAndCreatedAtGreaterThanEqual(String name, LocalDateTime from) {
        return this.jpa.countByIsActiveTrueAndNameNotIgnoreCaseAndCreatedAtGreaterThanEqual(name, from);
    }

    @Override
    public List<Workspace> findAllByIsActiveTrue() {
        return this.jpa.findAllByIsActiveTrue();
    }

    @Override
    public Optional<Workspace> findById(Long id) {
        return this.jpa.findById(id);
    }

    @Override
    public List<Workspace> findByOwnerIdAndNameIn(Long ownerId, Collection<String> names, WorkspaceRole role) {
        return this.jpa.findByOwnerIdAndNameIn(ownerId, names, role);
    }

    @Override
    public Workspace getReferenceById(Long id) {
        return this.jpa.getReferenceById(id);
    }

    @Override
    public Optional<User> lockOwner(Long ownerId) {
        return this.jpa.lockOwner(ownerId);
    }

    @Override
    public Workspace save(Workspace entity) {
        return this.jpa.save(entity);
    }

    @Override
    public List<Workspace> saveAll(Iterable<Workspace> entities) {
        return this.jpa.saveAll(entities);
    }
}
