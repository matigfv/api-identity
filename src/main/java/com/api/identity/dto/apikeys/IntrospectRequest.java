package com.api.identity.dto.apikeys;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IntrospectRequest(@NotBlank @Size(max = 100) String key) {
}
