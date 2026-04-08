package com.be.userservice.adapters.messaging;

import com.be.userservice.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class RabbitMqMessageSender {
    private final static Logger LOGGER = LoggerFactory.getLogger(RabbitMqMessageSender.class);

    private final RabbitTemplate rabbitTemplate;

    @Autowired
    public RabbitMqMessageSender(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendUserCreatedEvent(UserCreatedEvent event) {
        LOGGER.info("Sending UserCreatedEvent: " + event);
        this.rabbitTemplate.convertAndSend(
                "user.exchange",
                "user.created",
                event);
    }

    public void sendFriendAddedEvent(FriendAddedEvent event) {
        LOGGER.info("Sending FriendAddedEvent: " + event);
        this.rabbitTemplate.convertAndSend(
                "user.exchange",
                "friend.added",
                event);
    }

    public void sendFriendRemovedEvent(FriendRemovedEvent event) {
        LOGGER.info("Sending FriendRemovedEvent: " + event);
        this.rabbitTemplate.convertAndSend(
                "user.exchange",
                "friend.removed",
                event);
    }

    private void sendToQueue(String queue, Object message) {
        LOGGER.info("Sending message: " + message);
        this.rabbitTemplate.convertAndSend(queue, message);
    }
}
