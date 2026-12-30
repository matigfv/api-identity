package com.api.identity.dto.households;

public record HouseholdMemberDTO(
        Long userId,
        String email,
        String givenName,
        String familyName,
        int level,
        boolean self,
        boolean supervised,
        boolean canManage) {
}
