# Saga Design Explanation

## Overview
The project implements the **Saga orchestration pattern** to ensure data consistency across distributed services during post creation. The saga ensures that either all steps complete successfully, or all completed steps are compensated (rolled back) if any step fails.

## CreatePost Saga

### Purpose
Coordinates the creation of a new post with validation of related entities across multiple services and event publishing.

### Architecture Components

#### 1. **SagaStep Interface** ([saga/SagaStep.java](../post-service/src/main/java/com/be/postservice/domain/saga/SagaStep.java))
- Defines the contract for all saga steps
- Each step implements:
  - `execute()`: Performs the forward operation
  - `compensate()`: Rolls back the operation if later steps fail
  - `getStepName()`: Returns step identifier for logging

#### 2. **SagaExecutor** ([saga/SagaExecutor.java](../post-service/src/main/java/com/be/postservice/domain/saga/SagaExecutor.java))
- Central orchestrator that executes saga steps sequentially
- Maintains a list of completed steps
- On failure: automatically triggers compensation in **reverse order**
- Comprehensive logging for debugging and monitoring

#### 3. **CreatePostSagaContext** ([saga/CreatePostSagaContext.java](../post-service/src/main/java/com/be/postservice/domain/saga/CreatePostSagaContext.java))
- Shared context object passed through all saga steps
- Stores:
  - Original post data
  - Saved post (after persistence)
  - Validated user IDs
  - Failure reason (for error reporting)

### Saga Steps (Execution Order)

#### Step 1: ValidatePostAuthor ([saga/ValidatePostAuthorStep.java](../post-service/src/main/java/com/be/postservice/domain/saga/ValidatePostAuthorStep.java))
- **Execute**: Calls user-service via Eureka to verify the post author exists
- **Compensate**: No action needed (read-only validation)
- **Failure**: Returns false if author doesn't exist or service is unreachable

#### Step 2: ValidateTaggedUsers ([saga/ValidateTaggedUsersStep.java](../post-service/src/main/java/com/be/postservice/domain/saga/ValidateTaggedUsersStep.java))
- **Execute**: Validates all tagged users exist by calling user-service for each tagged user ID
- **Compensate**: No action needed (read-only validation)
- **Failure**: Returns false if any tagged user doesn't exist
- Tracks successfully validated users in context

#### Step 3: SavePost ([saga/SavePostStep.java](../post-service/src/main/java/com/be/postservice/domain/saga/SavePostStep.java))
- **Execute**: Persists the post to the database
- **Compensate**: **Deletes the saved post** from database (critical rollback action)
- **Failure**: Returns false if database operation fails
- Stores saved post in context for later steps

#### Step 4: PublishPostCreatedEvent ([saga/PublishPostCreatedEventStep.java](../post-service/src/main/java/com/be/postservice/domain/saga/PublishPostCreatedEventStep.java))
- **Execute**: Publishes PostCreatedEvent to RabbitMQ for feed-service and notification-service
- **Failure**: Returns false if message publishing fails
