package com.be.postservice.domain.saga;

import com.be.postservice.adapters.messaging.PostCreatedEvent;
import com.be.postservice.adapters.messaging.RabbitMqMessageSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

/**
 * Saga step: Publish PostCreatedEvent to notify other services
 */
@Component
public class PublishPostCreatedEventStep implements SagaStep<CreatePostSagaContext> {

    private static final Logger LOGGER = LoggerFactory.getLogger(PublishPostCreatedEventStep.class);

    private final RabbitMqMessageSender messageSender;

    public PublishPostCreatedEventStep(RabbitMqMessageSender messageSender) {
        this.messageSender = messageSender;
    }

    @Override
    public boolean execute(CreatePostSagaContext context) {
        try {
            LOGGER.info("Publishing PostCreatedEvent");

            PostCreatedEvent event = new PostCreatedEvent(
                    context.getSavedPost().getId(),
                    context.getSavedPost().getUserId(),
                    context.getSavedPost().getBody(),
                    new ArrayList<>(context.getSavedPost().getTaggedUserIds()));

            messageSender.sendPostCreatedEvent(event);
            LOGGER.info("PostCreatedEvent published successfully");
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to publish PostCreatedEvent: {}", e.getMessage(), e);
            context.setFailureReason("Failed to publish event: " + e.getMessage());
            return false;
        }
    }

    @Override
    public void compensate(CreatePostSagaContext context) {
        LOGGER.warn("COMPENSATING: Event was published but saga failed - consider publishing compensation event");
    }

    @Override
    public String getStepName() {
        return "PublishPostCreatedEvent";
    }
}
