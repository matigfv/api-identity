package com.api.identity.records.household;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record HouseholdAddMemberRequest(
        @NotBlank(message = "El email es requerido") @Email(message = "Formato de email inválido")
        @Size(max = 255, message = "El email es demasiado largo") String email,
        @NotNull(message = "El nivel es requerido") Integer level) {
}
