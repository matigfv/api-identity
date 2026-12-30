package com.api.identity.dto.users;

import com.api.identity.domain.users.UserType;
import lombok.Builder;

@Builder
public record UserToAdd(String email, String givenName, String familyName, boolean isFirstLogin, UserType userType) {
}
