package com.api.identity.records.household;

public record HouseholdInvitationDTO(Long id, String householdName, String email, String invitedByEmail, int level) {
}
