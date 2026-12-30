package com.api.identity.infrastructure.workspaces;

import com.api.identity.shared.config.RabbitConfig;
import com.api.identity.event.workspaces.MemberRemovedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class WorkspaceMembershipEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishMemberRemoved(MemberRemovedEvent event) {
        log.debug("Publicando remoción de {} del workspace {} (por {})",
                event.removedUserEmail(), event.workspaceId(), event.removedByEmail());
        rabbitTemplate.convertAndSend(
                RabbitConfig.IDENTITY_TOPIC_EXCHANGE,
                RabbitConfig.ROUTING_KEY_MEMBER_REMOVED,
                event);
    }
}
