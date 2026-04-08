package com.be.feedservice.adapters.messaging;

import com.be.feedservice.api.model.*;
import com.be.feedservice.domain.FeedService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * MessageListener handles incoming events from User Service and Post Service.
 */
@Component
public class MessageListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(MessageListener.class);

    private final FeedService feedService;

    public MessageListener(FeedService feedService) {
        this.feedService = feedService;
    }

    //User Service Events

    @RabbitListener(queues = RabbitMqConfig.FEED_USER_CREATED_QUEUE)
    public void onUserCreated(UserCreatedEvent event) {
        LOGGER.info("Received UserCreatedEvent: {}", event);
        try {
            feedService.handleUserCreated(event.getUserId(), event.getName());
        } catch (Exception e) {
            LOGGER.error("Error handling UserCreatedEvent", e);

        }
    }

    @RabbitListener(queues = RabbitMqConfig.FEED_FRIEND_ADDED_QUEUE)
    public void onFriendAdded(FriendAddedEvent event) {
        LOGGER.info("Received FriendAddedEvent: {}", event);
        try {
            feedService.handleFriendAdded(event.getUserId(), event.getFriendId());
        } catch (Exception e) {
            LOGGER.error("Error handling FriendAddedEvent", e);
        }
    }

    @RabbitListener(queues = RabbitMqConfig.FEED_FRIEND_REMOVED_QUEUE)
    public void onFriendRemoved(FriendRemovedEvent event) {
        LOGGER.info("Received FriendRemovedEvent: {}", event);
        try {
            feedService.handleFriendRemoved(event.getUserId(), event.getFriendId());
        } catch (Exception e) {
            LOGGER.error("Error handling FriendRemovedEvent", e);
        }
    }

    //Post Service Events 

    @RabbitListener(queues = RabbitMqConfig.FEED_POST_CREATED_QUEUE)
    public void onPostCreated(PostCreatedEvent event) {
        LOGGER.info("Received PostCreatedEvent: {}", event);
        try {
            feedService.handlePostCreated(
                    event.getPostId(),
                    event.getUserId(),
                    event.getBody(),
                    event.getTaggedUserIds());
        } catch (Exception e) {
            LOGGER.error("Error handling PostCreatedEvent", e);
        }
    }

    @RabbitListener(queues = RabbitMqConfig.FEED_POST_DELETED_QUEUE)
    public void onPostDeleted(PostDeletedEvent event) {
        LOGGER.info("Received PostDeletedEvent: {}", event);
        try {
            feedService.handlePostDeleted(event.getPostId(), event.getUserId());
        } catch (Exception e) {
            LOGGER.error("Error handling PostDeletedEvent", e);
        }
    }

    @RabbitListener(queues = RabbitMqConfig.FEED_LIKE_ADDED_QUEUE)
    public void onLikeAdded(LikeAddedEvent event) {
        LOGGER.info("Received LikeAddedEvent: {}", event);
        try {
            feedService.handleLikeAdded(event.getPostId());
        } catch (Exception e) {
            LOGGER.error("Error handling LikeAddedEvent", e);
        }
    }

    @RabbitListener(queues = RabbitMqConfig.FEED_LIKE_REMOVED_QUEUE)
    public void onLikeRemoved(LikeRemovedEvent event) {
        LOGGER.info("Received LikeRemovedEvent: {}", event);
        try {
            feedService.handleLikeRemoved(event.getPostId());
        } catch (Exception e) {
            LOGGER.error("Error handling LikeRemovedEvent", e);
        }
    }

    @RabbitListener(queues = RabbitMqConfig.FEED_COMMENT_ADDED_QUEUE)
    public void onCommentAdded(CommentAddedEvent event) {
        LOGGER.info("Received CommentAddedEvent: {}", event);
        try {
            feedService.handleCommentAdded(event.getPostId());
        } catch (Exception e) {
            LOGGER.error("Error handling CommentAddedEvent", e);
        }
    }

    @RabbitListener(queues = RabbitMqConfig.FEED_COMMENT_REMOVED_QUEUE)
    public void onCommentRemoved(CommentRemovedEvent event) {
        LOGGER.info("Received CommentRemovedEvent: {}", event);
        try {
            feedService.handleCommentRemoved(event.getPostId());
        } catch (Exception e) {
            LOGGER.error("Error handling CommentRemovedEvent", e);
        }
    }
}
