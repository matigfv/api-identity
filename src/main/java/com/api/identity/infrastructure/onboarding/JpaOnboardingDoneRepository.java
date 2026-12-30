package com.api.identity.infrastructure.onboarding;

import com.api.identity.domain.onboarding.OnboardingDone;
import com.api.identity.domain.onboarding.OnboardingDoneRepository;
import com.api.identity.infrastructure.onboarding.datasource.jpa.OnboardingDoneJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaOnboardingDoneRepository implements OnboardingDoneRepository {

    private final OnboardingDoneJpaRepository jpa;

    @Override
    public List<OnboardingDone> findAllWithUserAndApi() {
        return this.jpa.findAllWithUserAndApi();
    }

    @Override
    public Optional<OnboardingDone> findByUserEmailAndApiName(String email, String api) {
        return this.jpa.findByUserEmailAndApiName(email, api);
    }

    @Override
    public int markFirstLoginAsDone(Long userId) {
        return this.jpa.markFirstLoginAsDone(userId);
    }

    @Override
    public int markTourAsSeen(String email, String api) {
        return this.jpa.markTourAsSeen(email, api);
    }

    @Override
    public OnboardingDone save(OnboardingDone entity) {
        return this.jpa.save(entity);
    }
}
