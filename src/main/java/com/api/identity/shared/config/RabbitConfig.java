package com.api.identity.shared.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class RabbitConfig {

    public static final String IDENTITY_TOPIC_EXCHANGE = "identity.topic";
    public static final String ROUTING_KEY_INVITATION_SENT = "identity.invitation.sent";
    public static final String ROUTING_KEY_INVITATION_ACCEPTED = "identity.invitation.accepted";
    public static final String ROUTING_KEY_MEMBER_REMOVED = "identity.member.removed";

    public static final String ROUTING_KEY_HEARTBEAT = "identity.service.heartbeat";
    public static final String QUEUE_HEARTBEAT = "identity.service.heartbeat";

    private static final int HEARTBEAT_TTL_MILLIS = 45_000;

    @Bean
    Queue heartbeatQueue() {
        return QueueBuilder.durable(QUEUE_HEARTBEAT).ttl(HEARTBEAT_TTL_MILLIS).build();
    }

    @Bean
    Binding heartbeatBinding(Queue heartbeatQueue, TopicExchange identityTopicExchange) {
        return BindingBuilder.bind(heartbeatQueue).to(identityTopicExchange).with(ROUTING_KEY_HEARTBEAT);
    }

    @Bean
    public JacksonJsonMessageConverter jackson2JsonMessageConverter(JsonMapper jsonMapper) {
        return new JacksonJsonMessageConverter(jsonMapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, JacksonJsonMessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        return template;
    }

    @Bean
    TopicExchange identityTopicExchange() {
        return new TopicExchange(IDENTITY_TOPIC_EXCHANGE);
    }

    @Bean
    RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        RabbitAdmin admin = new RabbitAdmin(connectionFactory);
        admin.setAutoStartup(true);
        return admin;
    }
}
