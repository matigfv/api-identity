package com.api.identity.infrastructure.households;

import com.api.identity.domain.households.HouseholdInvitation;
import com.api.identity.domain.households.HouseholdInvitationRepository;
import com.api.identity.infrastructure.households.datasource.jpa.HouseholdInvitationJpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaHouseholdInvitationRepository implements HouseholdInvitationRepository {

    private final HouseholdInvitationJpaRepository jpa;

    @Override
    public void delete(HouseholdInvitation entity) {
        this.jpa.delete(entity);
    }

    @Override
    public boolean existsById(Long id) {
        return this.jpa.existsById(id);
    }

    @Override
    public List<HouseholdInvitation> findByEmailAndExpiresAtAfter(String email, LocalDateTime now) {
        return this.jpa.findByEmailAndExpiresAtAfter(email, now);
    }

    @Override
    public Optional<HouseholdInvitation> findByHouseholdIdAndEmail(Long householdId, String email) {
        return this.jpa.findByHouseholdIdAndEmail(householdId, email);
    }

    @Override
    public List<HouseholdInvitation> findByHouseholdIdAndExpiresAtAfter(Long householdId, LocalDateTime now) {
        return this.jpa.findByHouseholdIdAndExpiresAtAfter(householdId, now);
    }

    @Override
    public Optional<HouseholdInvitation> findById(Long id) {
        return this.jpa.findById(id);
    }

    @Override
    public HouseholdInvitation save(HouseholdInvitation entity) {
        return this.jpa.save(entity);
    }
}
