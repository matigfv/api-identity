package com.api.identity.dto.oidc;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OidcClientRequest(@NotBlank @Size(max = 255) String clientId) {
}
