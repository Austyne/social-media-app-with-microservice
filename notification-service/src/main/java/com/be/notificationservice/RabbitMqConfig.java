package com.be.notificationservice;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    // Post exchange and queues
    public static final String POST_EXCHANGE = "post.exchange";

    // Notification-service specific queues (don't share queues with other
    // consumers)
    public static final String NOTIFICATION_POST_CREATED_QUEUE = "notification.post.created.queue";
    public static final String NOTIFICATION_LIKE_ADDED_QUEUE = "notification.like.added.queue";
    public static final String NOTIFICATION_COMMENT_ADDED_QUEUE = "notification.comment.added.queue";

    public static final String POST_CREATED_ROUTING_KEY = "post.created";
    public static final String LIKE_ADDED_ROUTING_KEY = "like.added";
    public static final String COMMENT_ADDED_ROUTING_KEY = "comment.added";

    @Bean
    public TopicExchange postExchange() {
        return new TopicExchange(POST_EXCHANGE);
    }

    @Bean
    public Queue postCreatedQueue() {
        return new Queue(NOTIFICATION_POST_CREATED_QUEUE, true);
    }

    @Bean
    public Queue likeAddedQueue() {
        return new Queue(NOTIFICATION_LIKE_ADDED_QUEUE, true);
    }

    @Bean
    public Queue commentAddedQueue() {
        return new Queue(NOTIFICATION_COMMENT_ADDED_QUEUE, true);
    }

    @Bean
    public Binding postCreatedBinding() {
        return BindingBuilder.bind(postCreatedQueue())
                .to(postExchange())
                .with(POST_CREATED_ROUTING_KEY);
    }

    @Bean
    public Binding likeAddedBinding() {
        return BindingBuilder.bind(likeAddedQueue())
                .to(postExchange())
                .with(LIKE_ADDED_ROUTING_KEY);
    }

    @Bean
    public Binding commentAddedBinding() {
        return BindingBuilder.bind(commentAddedQueue())
                .to(postExchange())
                .with(COMMENT_ADDED_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter converter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            Jackson2JsonMessageConverter converter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(converter);
        factory.setConcurrentConsumers(1);
        factory.setMaxConcurrentConsumers(1);
        return factory;
    }
}
