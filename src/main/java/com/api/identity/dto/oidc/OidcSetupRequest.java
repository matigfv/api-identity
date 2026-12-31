package com.api.identity.dto.oidc;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record OidcSetupRequest(@NotBlank String token, @NotNull @Valid OidcSettings settings) {
}
