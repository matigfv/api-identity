package com.api.identity.dto.households;

public record HouseholdInvitationDTO(Long id, String householdName, String email, String invitedByEmail, int level) {
}
