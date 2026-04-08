package com.be.postservice.domain.saga;

import com.be.postservice.domain.Post;

import java.util.ArrayList;
import java.util.List;

/**
 * Context for the CreatePost saga execution.
 * Holds all data needed during saga execution and compensation.
 */
public class CreatePostSagaContext {
    private final Post post;
    private Post savedPost;
    private final List<Integer> validatedUserIds = new ArrayList<>();
    private String failureReason;

    public CreatePostSagaContext(Post post) {
        this.post = post;
    }

    public Post getPost() {
        return post;
    }

    public Post getSavedPost() {
        return savedPost;
    }

    public void setSavedPost(Post savedPost) {
        this.savedPost = savedPost;
    }

    public List<Integer> getValidatedUserIds() {
        return validatedUserIds;
    }

    public void addValidatedUserId(Integer userId) {
        this.validatedUserIds.add(userId);
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }
}
