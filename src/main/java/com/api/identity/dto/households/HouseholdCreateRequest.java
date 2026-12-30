package com.api.identity.dto.households;

import jakarta.validation.constraints.NotBlank;

public record HouseholdCreateRequest(@NotBlank(message = "El nombre es requerido") String name) {
}
