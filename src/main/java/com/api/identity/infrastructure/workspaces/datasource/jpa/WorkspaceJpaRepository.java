package com.api.identity.infrastructure.workspaces.datasource.jpa;

import com.api.identity.domain.workspaces.Workspace;
import com.api.identity.domain.workspaces.WorkspaceRole;
import java.util.Optional;
import com.api.identity.domain.users.User;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface WorkspaceJpaRepository extends JpaRepository<Workspace, Long> {

    @Query("""
            select distinct w from Workspace w
            join w.members m
            where m.user.id = :ownerId and m.role = :role and w.name in :names
            """)
    List<Workspace> findByOwnerIdAndNameIn(
            @Param("ownerId") Long ownerId,
            @Param("names") Collection<String> names,
            @Param("role") WorkspaceRole role);

    @Query("""
            select distinct w from Workspace w
            join w.members m
            where m.user.id = :userId
            """)
    List<Workspace> findByUserIn(@Param("userId") Long userId);

    List<Workspace> findAllByIsActiveTrue();

    /** Serializes create/rename for one owner: names are unique per owner and no DB constraint can say so. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :ownerId")
    Optional<User> lockOwner(@Param("ownerId") Long ownerId);

    long countByIsActiveTrueAndNameNotIgnoreCase(String name);

    long countByIsActiveTrueAndNameNotIgnoreCaseAndCreatedAtGreaterThanEqual(String name, LocalDateTime from);
}
