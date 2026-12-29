package com.api.identity.records.apikey;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IntrospectRequest(@NotBlank @Size(max = 100) String key) {
}
