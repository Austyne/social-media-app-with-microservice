package com.be.feedservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeedEntryRepository extends JpaRepository<FeedEntry, Long> {

    /**
     * Find all feed entries visible to a specific user
     */
    @Query("SELECT DISTINCT f FROM FeedEntry f " +
            "LEFT JOIN f.visibleToUserIds v " +
            "WHERE v = :userId " +
            "ORDER BY f.createdAt DESC")
    List<FeedEntry> findByVisibleToUserIdsContaining(@Param("userId") Integer userId);

    /**
     * Find all feed entries visible to a user, filtered by body text search
     */
    @Query("SELECT DISTINCT f FROM FeedEntry f " +
            "LEFT JOIN f.visibleToUserIds v " +
            "WHERE v = :userId AND LOWER(f.postBody) LIKE LOWER(CONCAT('%', :searchTerm, '%')) " +
            "ORDER BY f.createdAt DESC")
    List<FeedEntry> findByVisibleToUserIdsContainingAndPostBodyContainingIgnoreCase(
            @Param("userId") Integer userId,
            @Param("searchTerm") String searchTerm);

    /**
     * Find all feed entries visible to a user, filtered by post author (friend)
     */
    @Query("SELECT DISTINCT f FROM FeedEntry f " +
            "LEFT JOIN f.visibleToUserIds v " +
            "WHERE v = :userId AND f.postAuthorId = :friendId " +
            "ORDER BY f.createdAt DESC")
    List<FeedEntry> findByVisibleToUserIdsContainingAndPostAuthorId(
            @Param("userId") Integer userId,
            @Param("friendId") Integer friendId);

    /**
     * Find all feed entries visible to a user, filtered by tagged user
     */
    @Query("SELECT DISTINCT f FROM FeedEntry f " +
            "LEFT JOIN f.visibleToUserIds v " +
            "LEFT JOIN f.taggedUserIds t " +
            "WHERE v = :userId AND t = :taggedUserId " +
            "ORDER BY f.createdAt DESC")
    List<FeedEntry> findByVisibleToUserIdsContainingAndTaggedUserIdsContaining(
            @Param("userId") Integer userId,
            @Param("taggedUserId") Integer taggedUserId);


    Optional<FeedEntry> findByPostId(Integer postId);


    void deleteByPostId(Integer postId);


    List<FeedEntry> findByPostAuthorId(Integer postAuthorId);
}
