package com.be.postservice.domain.saga;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrates saga execution with compensation logic.
 * Implements the Saga orchestration pattern.
 */
@Component
public class SagaExecutor {

    private static final Logger LOGGER = LoggerFactory.getLogger(SagaExecutor.class);

    /**
     * Execute a saga with automatic compensation on failure
     * 
     * @param steps   List of saga steps to execute
     * @param context The execution context
     * @return true if all steps succeeded, false if any step failed
     */
    public <T> boolean executeSaga(List<SagaStep<T>> steps, T context) {
        List<SagaStep<T>> completedSteps = new ArrayList<>();

        LOGGER.info("Starting Saga Execution");

        try {
            for (SagaStep<T> step : steps) {
                LOGGER.info("Executing saga step: {}", step.getStepName());

                boolean success = step.execute(context);

                if (!success) {
                    LOGGER.error("Saga step FAILED: {}", step.getStepName());
                    LOGGER.info("Starting Saga Compensation");
                    compensate(completedSteps, context);
                    return false;
                }

                LOGGER.info("Saga step SUCCEEDED: {}", step.getStepName());
                completedSteps.add(step);
            }

            LOGGER.info("Saga Execution COMPLETED Successfully");
            return true;

        } catch (Exception e) {
            LOGGER.error("Saga execution failed with exception: {}", e.getMessage(), e);
            LOGGER.info("Starting Saga Compensation");
            compensate(completedSteps, context);
            return false;
        }
    }

    /**
     * Compensate (rollback) completed steps in reverse order
     */
    private <T> void compensate(List<SagaStep<T>> completedSteps, T context) {
        // Compensate in reverse order
        for (int i = completedSteps.size() - 1; i >= 0; i--) {
            SagaStep<T> step = completedSteps.get(i);
            try {
                LOGGER.info("Compensating saga step: {}", step.getStepName());
                step.compensate(context);
                LOGGER.info("Compensation SUCCEEDED: {}", step.getStepName());
            } catch (Exception e) {
                LOGGER.error("Compensation FAILED for step {}: {}", step.getStepName(), e.getMessage(), e);
                // Continue compensating other steps even if one fails
            }
        }
        LOGGER.info("=== Saga Compensation COMPLETED ===");
    }
}
