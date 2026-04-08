package com.be.feedservice.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.*;


@Entity
@Table(name = "feed_entries", indexes = {
        @Index(name = "idx_post_id", columnList = "postId"),
        @Index(name = "idx_post_author_id", columnList = "postAuthorId"),
        @Index(name = "idx_created_at", columnList = "createdAt")
})
public class FeedEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Integer postId;

    @Column(nullable = false)
    private Integer postAuthorId;

    @Column(nullable = false)
    private String postAuthorName;

    @Column(nullable = false, length = 5000)
    private String postBody;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "feed_entry_tagged_users", joinColumns = @JoinColumn(name = "feed_entry_id"))
    @Column(name = "user_id")
    private List<Integer> taggedUserIds = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "feed_entry_tagged_user_names", joinColumns = @JoinColumn(name = "feed_entry_id"))
    @MapKeyColumn(name = "user_id")
    @Column(name = "user_name")
    private Map<String, String> taggedUserNames = new HashMap<>();

 
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "feed_entry_visible_to", joinColumns = @JoinColumn(name = "feed_entry_id"))
    @Column(name = "user_id")
    private Set<Integer> visibleToUserIds = new HashSet<>();

    @Column(nullable = false)
    private Integer likeCount = 0;

    @Column(nullable = false)
    private Integer commentCount = 0;


    public FeedEntry() {
    }

    public FeedEntry(Integer postId, Integer postAuthorId, String postAuthorName, String postBody,
            OffsetDateTime createdAt) {
        this.postId = postId;
        this.postAuthorId = postAuthorId;
        this.postAuthorName = postAuthorName;
        this.postBody = postBody;
        this.createdAt = createdAt;
    }


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getPostId() {
        return postId;
    }

    public void setPostId(Integer postId) {
        this.postId = postId;
    }

    public Integer getPostAuthorId() {
        return postAuthorId;
    }

    public void setPostAuthorId(Integer postAuthorId) {
        this.postAuthorId = postAuthorId;
    }

    public String getPostAuthorName() {
        return postAuthorName;
    }

    public void setPostAuthorName(String postAuthorName) {
        this.postAuthorName = postAuthorName;
    }

    public String getPostBody() {
        return postBody;
    }

    public void setPostBody(String postBody) {
        this.postBody = postBody;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<Integer> getTaggedUserIds() {
        return taggedUserIds;
    }

    public void setTaggedUserIds(List<Integer> taggedUserIds) {
        this.taggedUserIds = taggedUserIds;
    }

    public Map<String, String> getTaggedUserNames() {
        return taggedUserNames;
    }

    public void setTaggedUserNames(Map<String, String> taggedUserNames) {
        this.taggedUserNames = taggedUserNames;
    }

    public Set<Integer> getVisibleToUserIds() {
        return visibleToUserIds;
    }

    public void setVisibleToUserIds(Set<Integer> visibleToUserIds) {
        this.visibleToUserIds = visibleToUserIds;
    }

    public Integer getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Integer likeCount) {
        this.likeCount = likeCount;
    }

    public Integer getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(Integer commentCount) {
        this.commentCount = commentCount;
    }


    public void incrementLikeCount() {
        this.likeCount++;
    }

    public void decrementLikeCount() {
        if (this.likeCount > 0) {
            this.likeCount--;
        }
    }

    public void incrementCommentCount() {
        this.commentCount++;
    }

    public void decrementCommentCount() {
        if (this.commentCount > 0) {
            this.commentCount--;
        }
    }

    public void addVisibleToUser(Integer userId) {
        this.visibleToUserIds.add(userId);
    }

    public void removeVisibleToUser(Integer userId) {
        this.visibleToUserIds.remove(userId);
    }
}
