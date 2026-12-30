package com.api.identity.dto.households;

import java.util.List;

public record HouseholdDTO(Long id, String name, boolean canManage, List<HouseholdMemberDTO> members,
        List<HouseholdInvitationDTO> invitations) {
}
