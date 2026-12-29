package com.api.identity.records.apikey;

import jakarta.validation.constraints.NotBlank;

public record IntrospectRequest(@NotBlank String key) {
}
