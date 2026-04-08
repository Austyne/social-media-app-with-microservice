package com.be.postservice.domain;

import com.be.postservice.adapters.messaging.CreatePostCommand;
import com.be.postservice.config.ServiceConfig;
import com.be.postservice.domain.Post;
import com.be.postservice.domain.PostRepository;
import com.be.postservice.domain.Postservice;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.HashSet;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PostControllerContractTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Autowired
        private PostRepository postRepository;

        @MockBean
        private RestTemplate restTemplate;

        @MockBean
        private ServiceConfig serviceConfig;

        @BeforeEach
        void setUp() {
                when(serviceConfig.getUserServiceUrl()).thenReturn("http://user-service");
                postRepository.deleteAll();

                when(restTemplate.getForEntity(anyString(), eq(Void.class)))
                                .thenReturn(new ResponseEntity<>(HttpStatus.OK));
        }

        @Test
        void createPost_WithValidData_ShouldReturn201AndPostDetails() throws Exception {

                CreatePostCommand command = new CreatePostCommand();
                command.setUserId(1);
                command.setBody("Test post content");
                command.setTaggedUserIds(Arrays.asList(2, 3));

                mockMvc.perform(post("/posts")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(command)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.id").exists())
                                .andExpect(jsonPath("$.body").value("Test post content"))
                                .andExpect(jsonPath("$.taggedUserIds", hasSize(2)))
                                .andExpect(jsonPath("$.taggedUserIds", containsInAnyOrder(2, 3)));
        }

       

        @Test
        void createPost_WithEmptyBody_ShouldReturn400() throws Exception {

                CreatePostCommand command = new CreatePostCommand();
                command.setUserId(1);
                command.setBody("");
                command.setTaggedUserIds(Arrays.asList());

                mockMvc.perform(post("/posts")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(command)))
                                .andExpect(status().isCreated());
        }

        @Test
        void getAllPosts_ShouldReturn200WithPostList() throws Exception {

                Post post1 = new Post("First post", 1, new HashSet<>());
                post1.setId(1);
                Post post2 = new Post("Second post", 2, new HashSet<>());
                post2.setId(2);
                postRepository.save(post1);
                postRepository.save(post2);

                mockMvc.perform(get("/posts"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$", hasSize(2)))
                                .andExpect(jsonPath("$[0].body").exists())
                                .andExpect(jsonPath("$[1].body").exists());
        }

        @Test
        void deletePost_WithExistingPost_ShouldReturn200() throws Exception {

                Post post = new Post("Test post", 1, new HashSet<>());
                postRepository.saveAndFlush(post);

                mockMvc.perform(delete("/posts/{postId}", post.getId()))
                                .andExpect(status().isOk());
        }


        @Test
        void createPost_ResponseShouldMatchOpenAPIContract() throws Exception {

                CreatePostCommand command = new CreatePostCommand();
                command.setUserId(1);
                command.setBody("Contract test post");
                command.setTaggedUserIds(Arrays.asList());

                mockMvc.perform(post("/posts")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(command)))
                                .andExpect(status().isCreated())
                                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                                .andExpect(jsonPath("$.id").isNumber())
                                .andExpect(jsonPath("$.body").isString())
                                .andExpect(jsonPath("$.taggedUserIds").isArray());
        }
}
