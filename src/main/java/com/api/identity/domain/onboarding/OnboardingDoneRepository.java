package com.api.identity.domain.onboarding;

import java.util.List;
import java.util.Optional;

public interface OnboardingDoneRepository {

    List<OnboardingDone> findAllWithUserAndApi();

    Optional<OnboardingDone> findByUserEmailAndApiName(String email, String api);

    int markFirstLoginAsDone(Long userId);

    int markTourAsSeen(String email, String api);

    OnboardingDone save(OnboardingDone entity);
}
