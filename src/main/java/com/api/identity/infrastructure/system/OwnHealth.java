package com.api.identity.infrastructure.system;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.boot.health.contributor.Status;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OwnHealth {
    private final HealthEndpoint healthEndpoint;

    public boolean isUp() {
        return Status.UP.equals(healthEndpoint.health().getStatus());
    }
}
