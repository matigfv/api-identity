package com.api.identity.dto.households;

import jakarta.validation.constraints.NotNull;

public record HouseholdChangeLevelRequest(@NotNull(message = "El nivel es requerido") Integer level) {
}
