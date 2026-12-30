package com.api.identity.infrastructure.households.datasource.jpa;

import com.api.identity.domain.households.Household;
import java.util.Optional;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HouseholdJpaRepository extends JpaRepository<Household, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Household h where h.id = :id")
    Optional<Household> lockById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select h from Household h
            where h.id in (select m.household.id from HouseholdMember m where m.user.email = :email)
            """)
    Optional<Household> lockByMemberEmail(@Param("email") String email);
}
