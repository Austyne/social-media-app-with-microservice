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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Saga step: Validate that all tagged users exist
 * Uses Eureka service discovery via @LoadBalanced RestTemplate
 */
@Component
public class ValidateTaggedUsersStep implements SagaStep<CreatePostSagaContext> {

    private static final Logger LOGGER = LoggerFactory.getLogger(ValidateTaggedUsersStep.class);

    private final RestTemplate restTemplate;
    private final ServiceConfig serviceConfig;

    public ValidateTaggedUsersStep(RestTemplate restTemplate, ServiceConfig serviceConfig) {
        this.restTemplate = restTemplate;
        this.serviceConfig = serviceConfig;
    }

    @Override
    public boolean execute(CreatePostSagaContext context) {
        Set<Integer> taggedUserIds = context.getPost().getTaggedUserIds();

        if (taggedUserIds == null || taggedUserIds.isEmpty()) {
            LOGGER.info("No tagged users to validate");
            return true;
        }

        LOGGER.info("Validating {} tagged users via Eureka service: {}",
                taggedUserIds.size(), serviceConfig.getUserServiceName());

        List<Integer> invalidUsers = new ArrayList<>();

        for (Integer userId : taggedUserIds) {
            if (!validateTaggedUser(userId, context)) {
                invalidUsers.add(userId);
            }
        }

        if (!invalidUsers.isEmpty()) {
            String reason = "Tagged user(s) do not exist: " + invalidUsers;
            context.setFailureReason(reason);
            LOGGER.error(reason);
            return false;
        }

        LOGGER.info("All {} tagged users validated successfully", taggedUserIds.size());
        return true;
    }

    @Override
    public void compensate(CreatePostSagaContext context) {
        LOGGER.info("No compensation needed for tagged user validation");
    }

    @Override
    public String getStepName() {
        return "ValidateTaggedUsers";
    }

    @CircuitBreaker(name = "user-service", fallbackMethod = "validateTaggedUserFallback")
    @Retry(name = "user-service")
    @TimeLimiter(name = "user-service")
    private boolean validateTaggedUser(Integer userId, CreatePostSagaContext context) {
        try {
            String url = serviceConfig.getUserServiceUrl() + "/users/" + userId + "/validate";
            LOGGER.debug("Validating user {} at URL: {}", userId, url);
            ResponseEntity<Void> response = restTemplate.getForEntity(url, Void.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                context.addValidatedUserId(userId);
                LOGGER.debug("Tagged user {} validated successfully", userId);
                return true;
            } else {
                return false;
            }
        } catch (Exception e) {
            LOGGER.error("Failed to validate tagged user {}: {}", userId, e.getMessage());
            return false;
        }
    }

    private boolean validateTaggedUserFallback(Integer userId, CreatePostSagaContext context, Exception e) {
        LOGGER.error("Circuit breaker activated for tagged user validation {}: {}", userId, e.getMessage());
        return false;
    }
}
