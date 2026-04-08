package com.be.postservice.domain;

import com.be.postservice.adapters.messaging.*;
import com.be.postservice.domain.saga.*;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
@Transactional
public class Postservice {

    private static final Logger LOGGER = LoggerFactory.getLogger(Postservice.class);

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final RabbitMqMessageSender messageSender;
    private final SagaExecutor sagaExecutor;
    private final ValidatePostAuthorStep validatePostAuthorStep;
    private final ValidateTaggedUsersStep validateTaggedUsersStep;
    private final SavePostStep savePostStep;
    private final PublishPostCreatedEventStep publishPostCreatedEventStep;

    public Postservice(PostRepository postRepository,
            CommentRepository commentRepository,
            RabbitMqMessageSender messageSender,
            SagaExecutor sagaExecutor,
            ValidatePostAuthorStep validatePostAuthorStep,
            ValidateTaggedUsersStep validateTaggedUsersStep,
            SavePostStep savePostStep,
            PublishPostCreatedEventStep publishPostCreatedEventStep) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.messageSender = messageSender;
        this.sagaExecutor = sagaExecutor;
        this.validatePostAuthorStep = validatePostAuthorStep;
        this.validateTaggedUsersStep = validateTaggedUsersStep;
        this.savePostStep = savePostStep;
        this.publishPostCreatedEventStep = publishPostCreatedEventStep;
    }

    public List<Post> getAllPosts() {
        return postRepository.findAll();
    }

    public Post getPostById(Integer id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new PostNotFoundException("Post with id" + id + " not found"));

    }

    public Post createPost(Post post) {
        LOGGER.info("Creating post using SAGA pattern for user {}", post.getUserId());


        CreatePostSagaContext context = new CreatePostSagaContext(post);


        List<SagaStep<CreatePostSagaContext>> steps = Arrays.asList(
                validatePostAuthorStep,
                validateTaggedUsersStep,
                savePostStep,
                publishPostCreatedEventStep);

        boolean success = sagaExecutor.executeSaga(steps, context);

        if (!success) {
            String errorMessage = context.getFailureReason() != null
                    ? context.getFailureReason()
                    : "Post creation failed during saga execution";
            LOGGER.error("Saga failed: {}", errorMessage);
            throw new IllegalArgumentException(errorMessage);
        }

        LOGGER.info("Saga completed successfully. Post created with ID: {}", context.getSavedPost().getId());
        return context.getSavedPost();
    }


    public void deletePost(Integer id) {
        Post post = getPostById(id);
        Integer userId = post.getUserId();
        if (post == null) {
            throw new IllegalArgumentException("Post with id " + id + " does not exist");
        }
        postRepository.delete(post);

        PostDeletedEvent event = new PostDeletedEvent(id, userId);
        messageSender.sendPostDeletedEvent(event);
    }

    public Post likePost(Integer postId, Integer userId) {
        Post post = postRepository.findById(postId).orElseThrow(() -> new IllegalArgumentException("Post not found"));
        if (post.getLikes().add(userId)) {
            postRepository.save(post);

            LikeAddedEvent event = new LikeAddedEvent(postId, userId, post.getUserId());
            messageSender.sendLikeAddedEvent(event);
        }
        return post;
    }

    public Post unlikePost(Integer postId, Integer userId) {
        Post post = postRepository.findById(postId).orElseThrow(() -> new IllegalArgumentException("Post not found"));
        if (post.getLikes().remove(userId)) {
            postRepository.save(post);
            LikeRemovedEvent event = new LikeRemovedEvent(postId, userId, post.getUserId());
            messageSender.sendLikeRemovedEvent(event);
        }
        return post;
    }

    public Post addComment(Integer postId, Integer userId, String content) {
        Post post = postRepository.findById(postId).orElseThrow(() -> new IllegalArgumentException("Post not found"));
        Comment comment = new Comment();
        comment.setPost(post);
        comment.setUserId(userId);
        comment.setContent(content);

        post.getComments().add(comment);
        Comment savedComment = commentRepository.save(comment);
        postRepository.save(post);


        CommentAddedEvent event = new CommentAddedEvent(
                savedComment.getId(),
                postId,
                userId,
                post.getUserId(),
                content);
        messageSender.sendCommentAddedEvent(event);

        return post;
    }

    public void removeComment(Integer commentId, Integer userId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("Comment not found"));
        if (!comment.getUserId().equals(userId)) {
            throw new IllegalStateException("You can only delete your own comments");
        }

        Integer postId = comment.getPost().getId();
        Integer postAuthorId = comment.getPost().getUserId();

        commentRepository.delete(comment);

        CommentRemovedEvent event = new CommentRemovedEvent(commentId, postId, userId, postAuthorId);
        messageSender.sendCommentRemovedEvent(event);
    }
}
