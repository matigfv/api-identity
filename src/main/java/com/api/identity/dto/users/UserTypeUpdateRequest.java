package com.api.identity.dto.users;

import com.api.identity.domain.users.UserType;
import jakarta.validation.constraints.NotNull;

public record UserTypeUpdateRequest(
        @NotNull(message = "El tipo de usuario es obligatorio")
        UserType userType
) { }
