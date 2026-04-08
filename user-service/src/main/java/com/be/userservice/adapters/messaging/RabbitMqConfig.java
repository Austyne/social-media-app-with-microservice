package com.be.userservice.adapters.messaging;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    public static final String USER_EXCHANGE = "user.exchange";
    public static final String USER_CREATED_QUEUE = "user.created.queue";
    public static final String FRIEND_ADDED_QUEUE = "friend.added.queue";
    public static final String FRIEND_REMOVED_QUEUE = "friend.removed.queue";

    public static final String USER_CREATED_ROUTING_KEY = "user.created";
    public static final String FRIEND_ADDED_ROUTING_KEY = "friend.added";
    public static final String FRIEND_REMOVED_ROUTING_KEY = "friend.removed";

    @Bean
    public TopicExchange userExchange() {
        return new TopicExchange(USER_EXCHANGE);
    }

    @Bean
    public Queue userCreatedQueue() {
        return new Queue(USER_CREATED_QUEUE, true);
    }

    @Bean
    public Queue friendAddedQueue() {
        return new Queue(FRIEND_ADDED_QUEUE, true);
    }

    @Bean
    public Queue friendRemovedQueue() {
        return new Queue(FRIEND_REMOVED_QUEUE, true);
    }

    @Bean
    public Binding userCreatedBinding() {
        return BindingBuilder.bind(userCreatedQueue())
                .to(userExchange())
                .with(USER_CREATED_ROUTING_KEY);
    }

    @Bean
    public Binding friendAddedBinding() {
        return BindingBuilder.bind(friendAddedQueue())
                .to(userExchange())
                .with(FRIEND_ADDED_ROUTING_KEY);
    }

    @Bean
    public Binding friendRemovedBinding() {
        return BindingBuilder.bind(friendRemovedQueue())
                .to(userExchange())
                .with(FRIEND_REMOVED_ROUTING_KEY);
    }

    @SuppressWarnings("removal")
    @Bean
    public Jackson2JsonMessageConverter converter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(Jackson2JsonMessageConverter converter,
            CachingConnectionFactory cachingConnectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(cachingConnectionFactory);
        rabbitTemplate.setMessageConverter(converter);
        return rabbitTemplate;
    }
}
