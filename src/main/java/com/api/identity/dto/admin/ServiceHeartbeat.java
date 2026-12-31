package com.api.identity.dto.admin;

import lombok.Builder;

@Builder
public record ServiceHeartbeat(String name, String version, boolean healthy) {
}
