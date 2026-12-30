package com.api.identity.infrastructure.households;

import com.api.identity.domain.households.HouseholdMember;
import com.api.identity.domain.households.HouseholdMemberRepository;
import com.api.identity.infrastructure.households.datasource.jpa.HouseholdMemberJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaHouseholdMemberRepository implements HouseholdMemberRepository {

    private final HouseholdMemberJpaRepository jpa;

    @Override
    public void delete(HouseholdMember entity) {
        this.jpa.delete(entity);
    }

    @Override
    public boolean existsByUserId(Long userId) {
        return this.jpa.existsByUserId(userId);
    }

    @Override
    public List<HouseholdMember> findByHouseholdIdOrderByLevelAscIdAsc(Long householdId) {
        return this.jpa.findByHouseholdIdOrderByLevelAscIdAsc(householdId);
    }

    @Override
    public Optional<HouseholdMember> findByUserEmail(String email) {
        return this.jpa.findByUserEmail(email);
    }

    @Override
    public Optional<HouseholdMember> findByUserId(Long userId) {
        return this.jpa.findByUserId(userId);
    }

    @Override
    public HouseholdMember save(HouseholdMember entity) {
        return this.jpa.save(entity);
    }
}
