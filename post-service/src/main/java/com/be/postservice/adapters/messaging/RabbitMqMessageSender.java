package com.be.postservice.adapters.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitMqMessageSender {

    private final RabbitTemplate rabbitTemplate;

    public RabbitMqMessageSender(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendPostCreatedEvent(PostCreatedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMqConfig.POST_EXCHANGE,
                RabbitMqConfig.POST_CREATED_ROUTING_KEY,
                event);
    }

    public void sendPostDeletedEvent(PostDeletedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMqConfig.POST_EXCHANGE,
                RabbitMqConfig.POST_DELETED_ROUTING_KEY,
                event);
    }

    public void sendLikeAddedEvent(LikeAddedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMqConfig.POST_EXCHANGE,
                RabbitMqConfig.LIKE_ADDED_ROUTING_KEY,
                event);
    }

    public void sendLikeRemovedEvent(LikeRemovedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMqConfig.POST_EXCHANGE,
                RabbitMqConfig.LIKE_REMOVED_ROUTING_KEY,
                event);
    }

    public void sendCommentAddedEvent(CommentAddedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMqConfig.POST_EXCHANGE,
                RabbitMqConfig.COMMENT_ADDED_ROUTING_KEY,
                event);
    }

    public void sendCommentRemovedEvent(CommentRemovedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMqConfig.POST_EXCHANGE,
                RabbitMqConfig.COMMENT_REMOVED_ROUTING_KEY,
                event);
    }
}
