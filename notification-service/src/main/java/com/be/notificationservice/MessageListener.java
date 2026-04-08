package com.be.notificationservice;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class MessageListener {

    private final Logger LOGGER = LoggerFactory.getLogger(MessageListener.class);

    @RabbitListener(queues = RabbitMqConfig.NOTIFICATION_POST_CREATED_QUEUE)
    public void onPostCreated(PostCreatedEvent event) {
        LOGGER.info("=== POST CREATED NOTIFICATION ===");
        LOGGER.info("Post {} created by user {}", event.getPostId(), event.getUserId());

        // Send email notification to each tagged user
        if (event.getTaggedUserIds() != null && !event.getTaggedUserIds().isEmpty()) {
            for (Integer taggedUserId : event.getTaggedUserIds()) {
                LOGGER.info("Sending email to user {}: You were tagged in a post by user {}",
                        taggedUserId, event.getUserId());
            }
        }
    }

    @RabbitListener(queues = RabbitMqConfig.NOTIFICATION_LIKE_ADDED_QUEUE)
    public void onLikeAdded(LikeAddedEvent event) {
        LOGGER.info("=== LIKE NOTIFICATION ===");
        LOGGER.info("User {} liked post {}", event.getUserId(), event.getPostId());
        LOGGER.info("Sending email to user {}: User {} liked your post",
                event.getPostAuthorId(), event.getUserId());
    }

    @RabbitListener(queues = RabbitMqConfig.NOTIFICATION_COMMENT_ADDED_QUEUE)
    public void onCommentAdded(CommentAddedEvent event) {
        LOGGER.info("=== COMMENT NOTIFICATION ===");
        LOGGER.info("User {} commented on post {}: '{}'",
                event.getUserId(), event.getPostId(), event.getContent());
        LOGGER.info("Sending email to user {}: User {} commented on your post: '{}'",
                event.getPostAuthorId(), event.getUserId(), event.getContent());
    }
}
