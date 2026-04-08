package com.be.postservice.adapters.web;

import com.be.postservice.adapters.messaging.ApiPost;
import com.be.postservice.adapters.messaging.CreatePostCommand;
import com.be.postservice.adapters.messaging.PostsPostIdCommentsPostRequest;
import com.be.postservice.adapters.messaging.PostsPostIdLikesPostRequest;
import com.be.postservice.domain.Post;
import com.be.postservice.domain.Postservice;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PostController implements PostApiDelegate, DefaultApiDelegate {
    private final Postservice postservice;

    public PostController(Postservice postservice) {
        this.postservice = postservice;
    }

    @Override
    public java.util.Optional<org.springframework.web.context.request.NativeWebRequest> getRequest() {
        return PostApiDelegate.super.getRequest();
    }

    @Override
    public ResponseEntity<ApiPost> createPost(CreatePostCommand createPostCommand) {
        // Create post with default userId since there's no authentication
        Post post = new Post(
                createPostCommand.getBody(),
                createPostCommand.getUserId(),
                new HashSet<>(createPostCommand.getTaggedUserIds()));

        Post savedPost = postservice.createPost(post);

        ApiPost apiPost = toApiPost(savedPost);

        return ResponseEntity.status(HttpStatus.CREATED).body(apiPost);
    }

    @Override
    public ResponseEntity<List<ApiPost>> getAllPosts() {
        List<Post> posts = postservice.getAllPosts();
        List<ApiPost> apiPosts = posts.stream()
                .map(this::toApiPost)
                .collect(Collectors.toList());

        return ResponseEntity.ok(apiPosts);
    }

    @Override
    public ResponseEntity<Void> postsPostIdDelete(Integer postId) {
        postservice.deletePost(postId);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> postsPostIdLikesPost(Integer postId, PostsPostIdLikesPostRequest request) {
        postservice.likePost(postId, request.getUserId());
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> postsPostIdLikesDelete(Integer postId, Integer userId) {
        postservice.unlikePost(postId, userId);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> postsPostIdCommentsPost(Integer postId, 
        PostsPostIdCommentsPostRequest request) {
        postservice.addComment(postId, request.getUserId(), request.getContent());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Override
    public ResponseEntity<Void> commentsCommentIdDelete(Integer commentId, Integer userId) {
        postservice.removeComment(commentId, userId);
        return ResponseEntity.ok().build();
    }

    private ApiPost toApiPost(Post post) {
        ApiPost apiPost = new ApiPost();
        apiPost.setId(post.getId());
        apiPost.setBody(post.getBody());
        apiPost.setTaggedUserIds(post.getTaggedUserIds().stream().toList());
        return apiPost;
    }
}
