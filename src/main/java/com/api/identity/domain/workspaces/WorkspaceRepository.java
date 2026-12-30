package com.api.identity.domain.workspaces;

import com.api.identity.domain.users.User;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface WorkspaceRepository {

    long countByIsActiveTrueAndNameNotIgnoreCase(String name);

    long countByIsActiveTrueAndNameNotIgnoreCaseAndCreatedAtGreaterThanEqual(String name, LocalDateTime from);

    List<Workspace> findAllByIsActiveTrue();

    Optional<Workspace> findById(Long id);

    List<Workspace> findByOwnerIdAndNameIn(Long ownerId, Collection<String> names, WorkspaceRole role);

    Workspace getReferenceById(Long id);

    Optional<User> lockOwner(Long ownerId);

    Workspace save(Workspace entity);

    List<Workspace> saveAll(Iterable<Workspace> entities);
}
