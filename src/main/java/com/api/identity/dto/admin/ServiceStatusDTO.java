package com.api.identity.dto.admin;

import lombok.Builder;

import java.time.Instant;

@Builder
public record ServiceStatusDTO(String name, ServiceState state, String version, String latestVersion,
                               boolean updateAvailable, Instant lastSeen) {
}
