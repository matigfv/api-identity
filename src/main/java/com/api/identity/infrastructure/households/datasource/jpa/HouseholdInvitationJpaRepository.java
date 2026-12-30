package com.api.identity.infrastructure.households.datasource.jpa;

import com.api.identity.domain.households.HouseholdInvitation;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HouseholdInvitationJpaRepository extends JpaRepository<HouseholdInvitation, Long> {

    Optional<HouseholdInvitation> findByHouseholdIdAndEmail(Long householdId, String email);

    List<HouseholdInvitation> findByHouseholdIdAndExpiresAtAfter(Long householdId, LocalDateTime now);

    List<HouseholdInvitation> findByEmailAndExpiresAtAfter(String email, LocalDateTime now);
}
