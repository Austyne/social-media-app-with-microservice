package com.be.feedservice.domain;

import com.be.feedservice.api.model.FeedEntryDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;


@Service
@Transactional
public class FeedService {

    private static final Logger LOGGER = LoggerFactory.getLogger(FeedService.class);

    private final FeedEntryRepository feedEntryRepository;
    private final UserCacheRepository userCacheRepository;

    public FeedService(FeedEntryRepository feedEntryRepository, UserCacheRepository userCacheRepository) {
        this.feedEntryRepository = feedEntryRepository;
        this.userCacheRepository = userCacheRepository;
    }


    public List<FeedEntryDto> getUserFeed(Integer userId, String search, Integer friendId, Integer taggedUserId) {
        LOGGER.info("Getting feed for user {} with filters: search={}, friendId={}, taggedUserId={}",
                userId, search, friendId, taggedUserId);

        List<FeedEntry> feedEntries;


        if (search != null && !search.isBlank()) {
            feedEntries = feedEntryRepository.findByVisibleToUserIdsContainingAndPostBodyContainingIgnoreCase(userId,
                    search);
        } else if (friendId != null) {
            feedEntries = feedEntryRepository.findByVisibleToUserIdsContainingAndPostAuthorId(userId, friendId);
        } else if (taggedUserId != null) {
            feedEntries = feedEntryRepository.findByVisibleToUserIdsContainingAndTaggedUserIdsContaining(userId,
                    taggedUserId);
        } else {
            feedEntries = feedEntryRepository.findByVisibleToUserIdsContaining(userId);
        }

        LOGGER.info("Found {} feed entries for user {}", feedEntries.size(), userId);

        return feedEntries.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }


    public void handleUserCreated(Integer userId, String name) {
        LOGGER.info("Handling UserCreatedEvent: userId={}, name={}", userId, name);

        UserCache userCache = new UserCache(userId, name);
        userCacheRepository.save(userCache);

        LOGGER.info("User {} cached in feed service", userId);
    }


    public void handleFriendAdded(Integer userId, Integer friendId) {
        LOGGER.info("Handling FriendAddedEvent: userId={}, friendId={}", userId, friendId);

        userCacheRepository.findById(userId).ifPresent(user -> {
            user.addFriend(friendId);
            userCacheRepository.save(user);
        });

        userCacheRepository.findById(friendId).ifPresent(friend -> {
            friend.addFriend(userId);
            userCacheRepository.save(friend);
        });


        List<FeedEntry> friendPosts = feedEntryRepository.findByPostAuthorId(friendId);
        for (FeedEntry post : friendPosts) {
            post.addVisibleToUser(userId);
            feedEntryRepository.save(post);
        }


        List<FeedEntry> userPosts = feedEntryRepository.findByPostAuthorId(userId);
        for (FeedEntry post : userPosts) {
            post.addVisibleToUser(friendId);
            feedEntryRepository.save(post);
        }

        LOGGER.info("Friend relationship added and feed visibility updated");
    }


    public void handleFriendRemoved(Integer userId, Integer friendId) {
        LOGGER.info("Handling FriendRemovedEvent: userId={}, friendId={}", userId, friendId);


        userCacheRepository.findById(userId).ifPresent(user -> {
            user.removeFriend(friendId);
            userCacheRepository.save(user);
        });

        userCacheRepository.findById(friendId).ifPresent(friend -> {
            friend.removeFriend(userId);
            userCacheRepository.save(friend);
        });


        List<FeedEntry> friendPosts = feedEntryRepository.findByPostAuthorId(friendId);
        for (FeedEntry post : friendPosts) {
            if (!post.getTaggedUserIds().contains(userId)) {
                post.removeVisibleToUser(userId);
                feedEntryRepository.save(post);
            }
        }


        List<FeedEntry> userPosts = feedEntryRepository.findByPostAuthorId(userId);
        for (FeedEntry post : userPosts) {
            if (!post.getTaggedUserIds().contains(friendId)) {
                post.removeVisibleToUser(friendId);
                feedEntryRepository.save(post);
            }
        }

        LOGGER.info("Friend relationship removed and feed visibility updated");
    }


    public void handlePostCreated(Integer postId, Integer userId, String body, List<Integer> taggedUserIds) {
        LOGGER.info("Handling PostCreatedEvent: postId={}, userId={}, taggedUsers={}", postId, userId, taggedUserIds);


        Optional<UserCache> authorCache = userCacheRepository.findById(userId);
        if (authorCache.isEmpty()) {
            LOGGER.warn("User {} not found in cache, creating placeholder", userId);
            UserCache newUser = new UserCache(userId, "User " + userId);
            userCacheRepository.save(newUser);
        }

        String authorName = authorCache.map(UserCache::getName).orElse("User " + userId);

        FeedEntry feedEntry = new FeedEntry(postId, userId, authorName, body, OffsetDateTime.now());
        feedEntry.setTaggedUserIds(new ArrayList<>(taggedUserIds));

    
        Map<String, String> taggedNames = new HashMap<>();
        for (Integer taggedId : taggedUserIds) {
            userCacheRepository.findById(taggedId).ifPresent(user -> {
                taggedNames.put(taggedId.toString(), user.getName());
            });
        }
        feedEntry.setTaggedUserNames(taggedNames);


        Set<Integer> visibleTo = new HashSet<>();
        visibleTo.add(userId);


        userCacheRepository.findById(userId).ifPresent(author -> {
            visibleTo.addAll(author.getFriendIds());
        });

        visibleTo.addAll(taggedUserIds);

        feedEntry.setVisibleToUserIds(visibleTo);

        feedEntryRepository.save(feedEntry);

        LOGGER.info("Feed entry created for post {}, visible to {} users", postId, visibleTo.size());
    }


    public void handlePostDeleted(Integer postId, Integer userId) {
        LOGGER.info("Handling PostDeletedEvent: postId={}, userId={}", postId, userId);

        feedEntryRepository.deleteByPostId(postId);

        LOGGER.info("Feed entry deleted for post {}", postId);
    }


    public void handleLikeAdded(Integer postId) {
        LOGGER.info("Handling LikeAddedEvent: postId={}", postId);

        feedEntryRepository.findByPostId(postId).ifPresent(feedEntry -> {
            feedEntry.incrementLikeCount();
            feedEntryRepository.save(feedEntry);
            LOGGER.info("Like count incremented for post {}", postId);
        });
    }

    public void handleLikeRemoved(Integer postId) {
        LOGGER.info("Handling LikeRemovedEvent: postId={}", postId);

        feedEntryRepository.findByPostId(postId).ifPresent(feedEntry -> {
            feedEntry.decrementLikeCount();
            feedEntryRepository.save(feedEntry);
            LOGGER.info("Like count decremented for post {}", postId);
        });
    }


    public void handleCommentAdded(Integer postId) {
        LOGGER.info("Handling CommentAddedEvent: postId={}", postId);

        feedEntryRepository.findByPostId(postId).ifPresent(feedEntry -> {
            feedEntry.incrementCommentCount();
            feedEntryRepository.save(feedEntry);
            LOGGER.info("Comment count incremented for post {}", postId);
        });
    }


    public void handleCommentRemoved(Integer postId) {
        LOGGER.info("Handling CommentRemovedEvent: postId={}", postId);

        feedEntryRepository.findByPostId(postId).ifPresent(feedEntry -> {
            feedEntry.decrementCommentCount();
            feedEntryRepository.save(feedEntry);
            LOGGER.info("Comment count decremented for post {}", postId);
        });
    }

    private FeedEntryDto toDto(FeedEntry feedEntry) {
        FeedEntryDto dto = new FeedEntryDto();
        dto.setId(feedEntry.getId());
        dto.setPostId(feedEntry.getPostId());
        dto.setPostAuthorId(feedEntry.getPostAuthorId());
        dto.setPostAuthorName(feedEntry.getPostAuthorName());
        dto.setPostBody(feedEntry.getPostBody());
        dto.setCreatedAt(feedEntry.getCreatedAt());
        dto.setTaggedUserIds(feedEntry.getTaggedUserIds());
        dto.setTaggedUserNames(feedEntry.getTaggedUserNames());
        dto.setLikeCount(feedEntry.getLikeCount());
        dto.setCommentCount(feedEntry.getCommentCount());
        return dto;
    }
}
