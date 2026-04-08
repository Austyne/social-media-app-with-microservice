package com.be.feedservice.adapters.web;

import com.be.feedservice.api.model.FeedEntryDto;
import com.be.feedservice.domain.FeedService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Implementation of the Feed API delegate.
 * Handles REST requests for retrieving personalized user feeds.
 */
@Component
public class FeedApiDelegateImpl implements FeedApiDelegate {

    private static final Logger LOGGER = LoggerFactory.getLogger(FeedApiDelegateImpl.class);

    private final FeedService feedService;

    public FeedApiDelegateImpl(FeedService feedService) {
        this.feedService = feedService;
    }

    @Override
    public ResponseEntity<List<FeedEntryDto>> getUserFeed(
            Integer userId,
            String search,
            Integer friendId,
            Integer taggedUserId) {

        LOGGER.info("GET /users/{}/feed - search={}, friendId={}, taggedUserId={}",
                userId, search, friendId, taggedUserId);

        List<FeedEntryDto> feed = feedService.getUserFeed(userId, search, friendId, taggedUserId);

        LOGGER.info("Returning {} feed entries for user {}", feed.size(), userId);

        return ResponseEntity.ok(feed);
    }
}
