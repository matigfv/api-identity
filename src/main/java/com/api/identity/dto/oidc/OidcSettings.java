package com.api.identity.dto.oidc;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record OidcSettings(
        @NotBlank @Size(max = 512) @Pattern(regexp = "https?://.+") String issuerUrl,
        @Size(max = 512) @Pattern(regexp = "(https?://.+)?") String jwksUrl,
        @Size(max = 255) String rolesClaim,
        @Size(max = 255) String scope,
        Map<@NotBlank @Size(max = 64) String, @NotBlank @Size(max = 255) String> clients) {
}
