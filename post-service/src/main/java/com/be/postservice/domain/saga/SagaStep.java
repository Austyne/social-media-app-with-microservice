package com.be.postservice.domain.saga;

/**
 * Represents a step in a saga transaction.
 * Each step can be executed and compensated (rolled back).
 */
public interface SagaStep<T> {
    boolean execute(T context);

    void compensate(T context);

    String getStepName();
}
