package com.api.identity.domain.households;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface HouseholdInvitationRepository {

    void delete(HouseholdInvitation entity);

    boolean existsById(Long id);

    List<HouseholdInvitation> findByEmailAndExpiresAtAfter(String email, LocalDateTime now);

    Optional<HouseholdInvitation> findByHouseholdIdAndEmail(Long householdId, String email);

    List<HouseholdInvitation> findByHouseholdIdAndExpiresAtAfter(Long householdId, LocalDateTime now);

    Optional<HouseholdInvitation> findById(Long id);

    HouseholdInvitation save(HouseholdInvitation entity);
}
