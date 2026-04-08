package com.be.postservice.domain;

import com.be.postservice.adapters.messaging.RabbitMqMessageSender;
import com.be.postservice.domain.saga.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class PostserviceUnitTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private RabbitMqMessageSender messageSender;

    @Mock
    private SagaExecutor sagaExecutor;

    @Mock
    private ValidatePostAuthorStep validatePostAuthorStep;

    @Mock
    private ValidateTaggedUsersStep validateTaggedUsersStep;

    @Mock
    private SavePostStep savePostStep;

    @Mock
    private PublishPostCreatedEventStep publishPostCreatedEventStep;

    private Postservice postservice;

    @BeforeEach
    void setUp() {
        postservice = new Postservice(
                postRepository,
                commentRepository,
                messageSender,
                sagaExecutor,
                validatePostAuthorStep,
                validateTaggedUsersStep,
                savePostStep,
                publishPostCreatedEventStep);
    }

    @Test
    void createPost_WithValidData_ShouldCallSagaExecutor() {
        Set<Integer> taggedUsers = new HashSet<>(Arrays.asList(2, 3));
        Post post = new Post("Test post content", 1, taggedUsers);
        Post savedPost = new Post("Test post content", 1, taggedUsers);
        savedPost.setId(1);

        when(sagaExecutor.executeSaga(anyList(), any(CreatePostSagaContext.class)))
                .thenAnswer(invocation -> {
                    CreatePostSagaContext context = invocation.getArgument(1);
                    context.setSavedPost(savedPost);
                    return true;
                });
        Post result = postservice.createPost(post);

        assertNotNull(result);
        assertEquals(1, result.getId());
        assertEquals("Test post content", result.getBody());
        assertEquals(1, result.getUserId());
        assertEquals(2, result.getTaggedUserIds().size());

        verify(sagaExecutor, times(1)).executeSaga(anyList(), any(CreatePostSagaContext.class));
    }

    @Test
    void createPost_WhenSagaFails_ShouldThrowException() {
        Post post = new Post("Test post", 1, new HashSet<>());

        when(sagaExecutor.executeSaga(anyList(), any(CreatePostSagaContext.class)))
                .thenAnswer(invocation -> {
                    CreatePostSagaContext context = invocation.getArgument(1);
                    context.setFailureReason("Post author does not exist");
                    return false;
                });


        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> postservice.createPost(post));

        assertTrue(exception.getMessage().contains("Post author does not exist"));
        verify(sagaExecutor, times(1)).executeSaga(anyList(), any(CreatePostSagaContext.class));
    }

    @Test
    void createPost_WithEmptyTaggedUsers_ShouldSucceed() {
        Post post = new Post("Test post without tags", 1, new HashSet<>());
        Post savedPost = new Post("Test post without tags", 1, new HashSet<>());
        savedPost.setId(1);

        when(sagaExecutor.executeSaga(anyList(), any(CreatePostSagaContext.class)))
                .thenAnswer(invocation -> {
                    CreatePostSagaContext context = invocation.getArgument(1);
                    context.setSavedPost(savedPost);
                    return true;
                });

        Post result = postservice.createPost(post);

        assertNotNull(result);
        assertTrue(result.getTaggedUserIds().isEmpty());
        verify(sagaExecutor, times(1)).executeSaga(anyList(), any(CreatePostSagaContext.class));
    }


    @Test
    void createPost_WhenSagaFailsWithoutReason_ShouldThrowExceptionWithDefaultMessage() {

        Post post = new Post("Test post", 1, new HashSet<>());

        when(sagaExecutor.executeSaga(anyList(), any(CreatePostSagaContext.class)))
                .thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> postservice.createPost(post));

        assertTrue(exception.getMessage().contains("Post creation failed during saga execution"));
    }

    @Test
    void createPost_WithMultipleTaggedUsers_ShouldSucceed() {

        Set<Integer> taggedUsers = new HashSet<>(Arrays.asList(2, 3, 4, 5, 6));
        Post post = new Post("Post with multiple tags", 1, taggedUsers);
        Post savedPost = new Post("Post with multiple tags", 1, taggedUsers);
        savedPost.setId(1);

        when(sagaExecutor.executeSaga(anyList(), any(CreatePostSagaContext.class)))
                .thenAnswer(invocation -> {
                    CreatePostSagaContext context = invocation.getArgument(1);
                    context.setSavedPost(savedPost);
                    return true;
                });
            
        Post result = postservice.createPost(post);

        assertNotNull(result);
        assertEquals(5, result.getTaggedUserIds().size());
    }


}
