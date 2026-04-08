package com.be.postservice.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;


@DataJpaTest
class PostDatabaseIntegrationTest {

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        postRepository.deleteAll();
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void savePost_WithValidData_ShouldPersistToDatabase() {

        Set<Integer> taggedUsers = new HashSet<>(Arrays.asList(2, 3));
        Post post = new Post("Test post content", 1, taggedUsers);

        Post savedPost = postRepository.save(post);
        entityManager.flush();
        entityManager.clear();

        assertNotNull(savedPost.getId());

        Optional<Post> retrievedPost = postRepository.findById(savedPost.getId());
        assertTrue(retrievedPost.isPresent());
        assertEquals("Test post content", retrievedPost.get().getBody());
        assertEquals(1, retrievedPost.get().getUserId());
        assertEquals(2, retrievedPost.get().getTaggedUserIds().size());
        assertTrue(retrievedPost.get().getTaggedUserIds().containsAll(Arrays.asList(2, 3)));
    }



    @Test
    void savePost_ShouldInitializeEmptyLikesAndComments() {
        Post post = new Post("Test post", 1, new HashSet<>());

        Post savedPost = postRepository.save(post);
        entityManager.flush();
        entityManager.clear();

        Optional<Post> retrievedPost = postRepository.findById(savedPost.getId());
        assertTrue(retrievedPost.isPresent());
        assertNotNull(retrievedPost.get().getLikes());
        assertNotNull(retrievedPost.get().getComments());
        assertTrue(retrievedPost.get().getLikes().isEmpty());
        assertTrue(retrievedPost.get().getComments().isEmpty());
    }


    @Test
    void findById_WithExistingPost_ShouldReturnPost() {
        Post post = new Post("Test post", 1, new HashSet<>());
        Post savedPost = postRepository.save(post);
        entityManager.flush();
        entityManager.clear();
        Optional<Post> retrievedPost = postRepository.findById(savedPost.getId());

        assertTrue(retrievedPost.isPresent());
        assertEquals(savedPost.getId(), retrievedPost.get().getId());
    }

    @Test
    void findById_WithNonExistingId_ShouldReturnEmpty() {
        Optional<Post> retrievedPost = postRepository.findById(999);

        assertFalse(retrievedPost.isPresent());
    }

    @Test
    void savePost_ShouldMaintainDataIntegrity() {
        Set<Integer> taggedUsers = new HashSet<>(Arrays.asList(10, 20, 30));
        Post post = new Post("Integrity test post", 5, taggedUsers);

        Post savedPost = postRepository.save(post);
        entityManager.flush();

        savedPost.setBody("Modified body");

        entityManager.clear(); 
        Optional<Post> retrievedPost = postRepository.findById(savedPost.getId());
        assertTrue(retrievedPost.isPresent());
        assertEquals("Integrity test post", retrievedPost.get().getBody()); 
    }


    @Test
    void deletePost_ShouldRemoveFromDatabase() {

        Post post = new Post("Post to delete", 1, new HashSet<>());
        Post savedPost = postRepository.save(post);
        entityManager.flush();
        Integer postId = savedPost.getId();


        postRepository.deleteById(postId);
        entityManager.flush();
        entityManager.clear();

        Optional<Post> retrievedPost = postRepository.findById(postId);
        assertFalse(retrievedPost.isPresent());
    }

    @Test
    void findAll_ShouldReturnAllPersistedPosts() {
        Post post1 = new Post("Post 1", 1, new HashSet<>());
        Post post2 = new Post("Post 2", 2, new HashSet<>());
        Post post3 = new Post("Post 3", 3, new HashSet<>());

        postRepository.save(post1);
        postRepository.save(post2);
        postRepository.save(post3);
        entityManager.flush();

        List<Post> allPosts = postRepository.findAll();
        assertEquals(3, allPosts.size());
    }
}
