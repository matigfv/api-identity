package com.api.identity.infrastructure.households.datasource.jpa;

import com.api.identity.domain.households.HouseholdMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HouseholdMemberJpaRepository extends JpaRepository<HouseholdMember, Long> {
    Optional<HouseholdMember> findByUserEmail(String email);

    Optional<HouseholdMember> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    List<HouseholdMember> findByHouseholdIdOrderByLevelAscIdAsc(Long householdId);
}
