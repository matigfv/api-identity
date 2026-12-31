package com.api.identity.infrastructure.system;

import com.api.identity.application.system.ServiceStatusService;
import com.api.identity.dto.admin.ServiceHeartbeat;
import com.api.identity.shared.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@RegisterReflectionForBinding(ServiceHeartbeat.class)
public class ServiceHeartbeatListener {
    private final ServiceStatusService serviceStatusService;

    @RabbitListener(queues = RabbitConfig.QUEUE_HEARTBEAT)
    public void onHeartbeat(ServiceHeartbeat heartbeat) {
        serviceStatusService.record(heartbeat, Instant.now());
    }
}
