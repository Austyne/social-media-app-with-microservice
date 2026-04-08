package com.be.feedservice.domain;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

/**
 * UserCache stores denormalized user data for quick lookup when building feed
 * entries.
 */
@Entity
@Table(name = "user_cache")
public class UserCache {

    @Id
    private Integer userId;

    @Column(nullable = false)
    private String name;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_friends", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "friend_id")
    private Set<Integer> friendIds = new HashSet<>();


    public UserCache() {
    }

    public UserCache(Integer userId, String name) {
        this.userId = userId;
        this.name = name;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Set<Integer> getFriendIds() {
        return friendIds;
    }

    public void setFriendIds(Set<Integer> friendIds) {
        this.friendIds = friendIds;
    }


    public void addFriend(Integer friendId) {
        this.friendIds.add(friendId);
    }

    public void removeFriend(Integer friendId) {
        this.friendIds.remove(friendId);
    }
}
