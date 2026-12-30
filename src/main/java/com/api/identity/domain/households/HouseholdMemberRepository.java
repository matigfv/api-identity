package com.api.identity.domain.households;

import java.util.List;
import java.util.Optional;

public interface HouseholdMemberRepository {

    void delete(HouseholdMember entity);

    boolean existsByUserId(Long userId);

    List<HouseholdMember> findByHouseholdIdOrderByLevelAscIdAsc(Long householdId);

    Optional<HouseholdMember> findByUserEmail(String email);

    Optional<HouseholdMember> findByUserId(Long userId);

    HouseholdMember save(HouseholdMember entity);
}
