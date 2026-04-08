package com.be.feedservice.adapters.messaging;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class RabbitMqConfig {

    // User Exchange and Queues
    public static final String USER_EXCHANGE = "user.exchange";
    public static final String FEED_USER_CREATED_QUEUE = "feed.user.created.queue";
    public static final String FEED_FRIEND_ADDED_QUEUE = "feed.friend.added.queue";
    public static final String FEED_FRIEND_REMOVED_QUEUE = "feed.friend.removed.queue";

    // Post Exchange and Queues
    public static final String POST_EXCHANGE = "post.exchange";
    public static final String FEED_POST_CREATED_QUEUE = "feed.post.created.queue";
    public static final String FEED_POST_DELETED_QUEUE = "feed.post.deleted.queue";
    public static final String FEED_LIKE_ADDED_QUEUE = "feed.like.added.queue";
    public static final String FEED_LIKE_REMOVED_QUEUE = "feed.like.removed.queue";
    public static final String FEED_COMMENT_ADDED_QUEUE = "feed.comment.added.queue";
    public static final String FEED_COMMENT_REMOVED_QUEUE = "feed.comment.removed.queue";

    // Routing Keys
    public static final String USER_CREATED_ROUTING_KEY = "user.created";
    public static final String FRIEND_ADDED_ROUTING_KEY = "friend.added";
    public static final String FRIEND_REMOVED_ROUTING_KEY = "friend.removed";
    public static final String POST_CREATED_ROUTING_KEY = "post.created";
    public static final String POST_DELETED_ROUTING_KEY = "post.deleted";
    public static final String LIKE_ADDED_ROUTING_KEY = "like.added";
    public static final String LIKE_REMOVED_ROUTING_KEY = "like.removed";
    public static final String COMMENT_ADDED_ROUTING_KEY = "comment.added";
    public static final String COMMENT_REMOVED_ROUTING_KEY = "comment.removed";


    @Bean
    public TopicExchange userExchange() {
        return new TopicExchange(USER_EXCHANGE);
    }


    @Bean
    public TopicExchange postExchange() {
        return new TopicExchange(POST_EXCHANGE);
    }

    // User Event Queues for Feed Service
    @Bean
    public Queue feedUserCreatedQueue() {
        return new Queue(FEED_USER_CREATED_QUEUE, true);
    }

    @Bean
    public Queue feedFriendAddedQueue() {
        return new Queue(FEED_FRIEND_ADDED_QUEUE, true);
    }

    @Bean
    public Queue feedFriendRemovedQueue() {
        return new Queue(FEED_FRIEND_REMOVED_QUEUE, true);
    }

    // Post Event Queues for Feed Service
    @Bean
    public Queue feedPostCreatedQueue() {
        return new Queue(FEED_POST_CREATED_QUEUE, true);
    }

    @Bean
    public Queue feedPostDeletedQueue() {
        return new Queue(FEED_POST_DELETED_QUEUE, true);
    }

    @Bean
    public Queue feedLikeAddedQueue() {
        return new Queue(FEED_LIKE_ADDED_QUEUE, true);
    }

    @Bean
    public Queue feedLikeRemovedQueue() {
        return new Queue(FEED_LIKE_REMOVED_QUEUE, true);
    }

    @Bean
    public Queue feedCommentAddedQueue() {
        return new Queue(FEED_COMMENT_ADDED_QUEUE, true);
    }

    @Bean
    public Queue feedCommentRemovedQueue() {
        return new Queue(FEED_COMMENT_REMOVED_QUEUE, true);
    }

    // Bindings for User Events
    @Bean
    public Binding feedUserCreatedBinding() {
        return BindingBuilder.bind(feedUserCreatedQueue())
                .to(userExchange())
                .with(USER_CREATED_ROUTING_KEY);
    }

    @Bean
    public Binding feedFriendAddedBinding() {
        return BindingBuilder.bind(feedFriendAddedQueue())
                .to(userExchange())
                .with(FRIEND_ADDED_ROUTING_KEY);
    }

    @Bean
    public Binding feedFriendRemovedBinding() {
        return BindingBuilder.bind(feedFriendRemovedQueue())
                .to(userExchange())
                .with(FRIEND_REMOVED_ROUTING_KEY);
    }

    // Bindings for Post Events
    @Bean
    public Binding feedPostCreatedBinding() {
        return BindingBuilder.bind(feedPostCreatedQueue())
                .to(postExchange())
                .with(POST_CREATED_ROUTING_KEY);
    }

    @Bean
    public Binding feedPostDeletedBinding() {
        return BindingBuilder.bind(feedPostDeletedQueue())
                .to(postExchange())
                .with(POST_DELETED_ROUTING_KEY);
    }

    @Bean
    public Binding feedLikeAddedBinding() {
        return BindingBuilder.bind(feedLikeAddedQueue())
                .to(postExchange())
                .with(LIKE_ADDED_ROUTING_KEY);
    }

    @Bean
    public Binding feedLikeRemovedBinding() {
        return BindingBuilder.bind(feedLikeRemovedQueue())
                .to(postExchange())
                .with(LIKE_REMOVED_ROUTING_KEY);
    }

    @Bean
    public Binding feedCommentAddedBinding() {
        return BindingBuilder.bind(feedCommentAddedQueue())
                .to(postExchange())
                .with(COMMENT_ADDED_ROUTING_KEY);
    }

    @Bean
    public Binding feedCommentRemovedBinding() {
        return BindingBuilder.bind(feedCommentRemovedQueue())
                .to(postExchange())
                .with(COMMENT_REMOVED_ROUTING_KEY);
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
