package com.be.postservice.domain.saga;

import com.be.postservice.config.ServiceConfig;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Saga step: Validate that the post author exists
 * Uses Eureka service discovery via @LoadBalanced RestTemplate
 */
@Component
public class ValidatePostAuthorStep implements SagaStep<CreatePostSagaContext> {

    private static final Logger LOGGER = LoggerFactory.getLogger(ValidatePostAuthorStep.class);

    private final RestTemplate restTemplate;
    private final ServiceConfig serviceConfig;

    public ValidatePostAuthorStep(RestTemplate restTemplate, ServiceConfig serviceConfig) {
        this.restTemplate = restTemplate;
        this.serviceConfig = serviceConfig;
    }

    @Override
    public boolean execute(CreatePostSagaContext context) {
        Integer authorId = context.getPost().getUserId();
        LOGGER.info("Validating post author: {} via Eureka service: {}",
                authorId, serviceConfig.getUserServiceName());

        try {
            String url = serviceConfig.getUserServiceUrl() + "/users/" + authorId + "/validate";
            LOGGER.debug("Calling URL: {}", url);
            ResponseEntity<Void> response = restTemplate.getForEntity(url, Void.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                LOGGER.info("Post author {} validated successfully", authorId);
                return true;
            } else {
                context.setFailureReason("Post author " + authorId + " does not exist");
                return false;
            }
        } catch (Exception e) {
            LOGGER.error("Failed to validate post author {}: {}", authorId, e.getMessage());
            context.setFailureReason("Post author " + authorId + " does not exist or validation failed");
            return false;
        }
    }

    @Override
    public void compensate(CreatePostSagaContext context) {
    }

    @Override
    public String getStepName() {
        return "ValidatePostAuthor";
    }
}
