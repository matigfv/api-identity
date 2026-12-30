package com.api.identity.infrastructure.households;

import com.api.identity.domain.households.Household;
import com.api.identity.domain.households.HouseholdRepository;
import com.api.identity.infrastructure.households.datasource.jpa.HouseholdJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaHouseholdRepository implements HouseholdRepository {

    private final HouseholdJpaRepository jpa;

    @Override
    public void delete(Household entity) {
        this.jpa.delete(entity);
    }

    @Override
    public Optional<Household> lockById(Long id) {
        return this.jpa.lockById(id);
    }

    @Override
    public Optional<Household> lockByMemberEmail(String email) {
        return this.jpa.lockByMemberEmail(email);
    }

    @Override
    public Household save(Household entity) {
        return this.jpa.save(entity);
    }
}
