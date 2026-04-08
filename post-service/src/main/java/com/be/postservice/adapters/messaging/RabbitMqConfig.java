package com.be.postservice.adapters.messaging;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    public static final String POST_EXCHANGE = "post.exchange";
    public static final String POST_CREATED_QUEUE = "post.created.queue";
    public static final String POST_DELETED_QUEUE = "post.deleted.queue";
    public static final String LIKE_ADDED_QUEUE = "like.added.queue";
    public static final String LIKE_REMOVED_QUEUE = "like.removed.queue";
    public static final String COMMENT_ADDED_QUEUE = "comment.added.queue";
    public static final String COMMENT_REMOVED_QUEUE = "comment.removed.queue";

    public static final String POST_CREATED_ROUTING_KEY = "post.created";
    public static final String POST_DELETED_ROUTING_KEY = "post.deleted";
    public static final String LIKE_ADDED_ROUTING_KEY = "like.added";
    public static final String LIKE_REMOVED_ROUTING_KEY = "like.removed";
    public static final String COMMENT_ADDED_ROUTING_KEY = "comment.added";
    public static final String COMMENT_REMOVED_ROUTING_KEY = "comment.removed";

    @Bean
    public TopicExchange postExchange() {
        return new TopicExchange(POST_EXCHANGE);
    }

    @Bean
    public Queue postCreatedQueue() {
        return new Queue(POST_CREATED_QUEUE, true);
    }

    @Bean
    public Queue postDeletedQueue() {
        return new Queue(POST_DELETED_QUEUE, true);
    }

    @Bean
    public Queue likeAddedQueue() {
        return new Queue(LIKE_ADDED_QUEUE, true);
    }

    @Bean
    public Queue likeRemovedQueue() {
        return new Queue(LIKE_REMOVED_QUEUE, true);
    }

    @Bean
    public Queue commentAddedQueue() {
        return new Queue(COMMENT_ADDED_QUEUE, true);
    }

    @Bean
    public Queue commentRemovedQueue() {
        return new Queue(COMMENT_REMOVED_QUEUE, true);
    }

    @Bean
    public Binding postCreatedBinding() {
        return BindingBuilder.bind(postCreatedQueue())
                .to(postExchange())
                .with(POST_CREATED_ROUTING_KEY);
    }

    @Bean
    public Binding postDeletedBinding() {
        return BindingBuilder.bind(postDeletedQueue())
                .to(postExchange())
                .with(POST_DELETED_ROUTING_KEY);
    }

    @Bean
    public Binding likeAddedBinding() {
        return BindingBuilder.bind(likeAddedQueue())
                .to(postExchange())
                .with(LIKE_ADDED_ROUTING_KEY);
    }

    @Bean
    public Binding likeRemovedBinding() {
        return BindingBuilder.bind(likeRemovedQueue())
                .to(postExchange())
                .with(LIKE_REMOVED_ROUTING_KEY);
    }

    @Bean
    public Binding commentAddedBinding() {
        return BindingBuilder.bind(commentAddedQueue())
                .to(postExchange())
                .with(COMMENT_ADDED_ROUTING_KEY);
    }

    @Bean
    public Binding commentRemovedBinding() {
        return BindingBuilder.bind(commentRemovedQueue())
                .to(postExchange())
                .with(COMMENT_REMOVED_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}
