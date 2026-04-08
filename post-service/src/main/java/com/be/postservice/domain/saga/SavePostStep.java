package com.be.postservice.domain.saga;

import com.be.postservice.domain.Post;
import com.be.postservice.domain.PostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Saga step: Save the post to the database
 */
@Component
public class SavePostStep implements SagaStep<CreatePostSagaContext> {

    private static final Logger LOGGER = LoggerFactory.getLogger(SavePostStep.class);

    private final PostRepository postRepository;

    public SavePostStep(PostRepository postRepository) {
        this.postRepository = postRepository;
    }

    @Override
    public boolean execute(CreatePostSagaContext context) {
        try {
            LOGGER.info("Saving post to database");
            Post savedPost = postRepository.save(context.getPost());
            context.setSavedPost(savedPost);
            LOGGER.info("Post saved with ID: {}", savedPost.getId());
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to save post: {}", e.getMessage(), e);
            context.setFailureReason("Failed to save post: " + e.getMessage());
            return false;
        }
    }

    @Override
    public void compensate(CreatePostSagaContext context) {
        // Delete the saved post as compensation
        if (context.getSavedPost() != null && context.getSavedPost().getId() != null) {
            try {
                LOGGER.warn("COMPENSATING: Deleting post with ID {}", context.getSavedPost().getId());
                postRepository.deleteById(context.getSavedPost().getId());
                LOGGER.info("Post deleted as part of compensation");
            } catch (Exception e) {
                LOGGER.error("Failed to delete post during compensation: {}", e.getMessage(), e);
            }
        }
    }

    @Override
    public String getStepName() {
        return "SavePost";
    }
}
