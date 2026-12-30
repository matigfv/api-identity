package com.api.identity.domain.households;

import java.util.Optional;

public interface HouseholdRepository {

    void delete(Household entity);

    Optional<Household> lockById(Long id);

    Optional<Household> lockByMemberEmail(String email);

    Household save(Household entity);
}
