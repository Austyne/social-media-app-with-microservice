# Feed Service - CQRS Implementation

## Overview

The **Feed Service** implements the **CQRS (Command Query Responsibility Segregation)** pattern to provide fast, personalized feeds for users in the social network. It maintains a **materialized view** (read model) that is updated asynchronously via events from other services.

## Architecture Pattern: CQRS

### Why CQRS for Feeds?

1. **Performance**: Query from a local, denormalized database instead of making multiple service calls
2. **Resilience**: Feed works even if user-service or post-service is down
3. **Scalability**: Read model can be optimized and scaled independently
4. **Complex Queries**: Filter by text, friends, and tags in a single query

### Event-Driven Materialized View

The feed service subscribes to events from:
- **User Service**: User creation, friend relationships
- **Post Service**: Post creation/deletion, likes, comments

When events occur, the feed service updates its local database to keep the materialized view synchronized.

## Domain Model

### FeedEntry (Denormalized Entity)

```java
@Entity
public class FeedEntry {
    Long id;                          // Internal ID
    Integer postId;                   // Original post ID
    Integer postAuthorId;             // Post author
    String postAuthorName;            // DENORMALIZED - from user cache
    String postBody;                  // Post content
    LocalDateTime createdAt;          // Creation timestamp
    List<Integer> taggedUserIds;      // Tagged users
    Map<String, String> taggedUserNames; // DENORMALIZED - user IDs to names
    Set<Integer> visibleToUserIds;    // Who can see this in their feed
    Integer likeCount;                // Aggregated like count
    Integer commentCount;             // Aggregated comment count
}
```

**Key Design Decision**: `visibleToUserIds` contains all user IDs who should see this post:
- Post author
- Friends of the post author
- Tagged users

This enables fast queries: "Give me all posts where visibleToUserIds contains my userId"

### UserCache (Support Entity)

Caches user information for denormalization:
```java
@Entity
public class UserCache {
    Integer userId;
    String name;
    Set<Integer> friendIds;  // For calculating feed visibility
}
```

## Event Handlers

### From User Service

| Event | Action |
|-------|--------|
| `UserCreatedEvent` | Cache user name for denormalization |
| `FriendAddedEvent` | Update friend relationships + add friend's posts to user's feed visibility |
| `FriendRemovedEvent` | Remove friend relationship + hide friend's posts (unless tagged) |

### From Post Service

| Event | Action |
|-------|--------|
| `PostCreatedEvent` | Create `FeedEntry`, calculate `visibleToUserIds`, denormalize names |
| `PostDeletedEvent` | Delete `FeedEntry` |
| `LikeAddedEvent` | Increment `likeCount` |
| `LikeRemovedEvent` | Decrement `likeCount` |
| `CommentAddedEvent` | Increment `commentCount` |
| `CommentRemovedEvent` | Decrement `commentCount` |

## API Endpoints

### Get User Feed

```http
GET /users/{userId}/feed
```

**Query Parameters:**
- `search` (optional): Filter by post body text (e.g., "cats")
- `friendId` (optional): Show only posts from this friend
- `taggedUserId` (optional): Show only posts where this user is tagged

**Response:**
```json
[
  {
    "id": 1,
    "postId": 101,
    "postAuthorId": 5,
    "postAuthorName": "John Doe",
    "postBody": "This is a post about cats",
    "createdAt": "2026-01-04T10:30:00",
    "taggedUserIds": [2, 3],
    "taggedUserNames": {
      "2": "Alice Smith",
      "3": "Bob Johnson"
    },
    "likeCount": 10,
    "commentCount": 3
  }
]
```

## Feed Visibility Rules

A post is visible in a user's feed if:
1. **User is the post author** (own posts)
2. **User is a friend of the post author** (friends' posts)
3. **User is tagged in the post** (tagged posts)

These rules are encoded in the `visibleToUserIds` set when the post is created or when friendships change.

## Saga vs CQRS: When to Use What?

### ❌ Feed Service does NOT use Sagas

Sagas are for **orchestrating distributed transactions** (write operations). Feed service is purely a **read model**.

### ✅ Post Service DOES use Saga Pattern

When creating a post, the Post Service implements a **Saga** (orchestration pattern):

1. **Validate tagged users exist** (call User Service or check cache)
2. **Create post** in database
3. **Publish PostCreatedEvent**
4. **Compensate if validation fails** (rollback post creation)

This is already implemented in your post-service when it validates tagged users before creating posts.

## Eventual Consistency

The feed service operates on **eventual consistency**:

1. User creates a post → Post Service saves it
2. Post Service publishes `PostCreatedEvent` to RabbitMQ
3. Feed Service receives event (milliseconds later)
4. Feed Service creates `FeedEntry` in its database
5. User queries feed → sees the post

**Trade-off**: Small delay (milliseconds) between post creation and feed appearance, but massive performance and resilience gains.

## How to Run

### 1. Start RabbitMQ

```bash
cd middleware
docker-compose up -d
```

RabbitMQ Management UI: http://localhost:15672 (guest/guest)

### 2. Build Feed Service

```bash
cd feed-service
mvn clean install
```

This will:
- Generate API classes from `feed-service-api.yml`
- Generate event POJOs from OpenAPI schemas
- Compile the service

### 3. Start Services in Order

```bash
# Terminal 1: Service Registry
cd service-registry
mvn spring-boot:run

# Terminal 2: User Service
cd user-service
mvn spring-boot:run

# Terminal 3: Post Service
cd post-service
mvn spring-boot:run

# Terminal 4: Notification Service
cd notification-service
mvn spring-boot:run

# Terminal 5: Feed Service
cd feed-service
mvn spring-boot:run

# Terminal 6: API Gateway
cd api-gateway
mvn spring-boot:run
```

### 4. Test the Feed

```bash
# 1. Create users
curl -X POST http://localhost:8083/users \
  -H "Content-Type: application/json" \
  -d '{"name": "Alice", "email": "alice@example.com"}'

curl -X POST http://localhost:8083/users \
  -H "Content-Type: application/json" \
  -d '{"name": "Bob", "email": "bob@example.com"}'

# 2. Add friendship
curl -X POST http://localhost:8083/users/1/friends \
  -H "Content-Type: application/json" \
  -d '{"friendId": 2}'

# 3. Create a post (Bob creates, tags Alice)
curl -X POST http://localhost:8083/posts \
  -H "Content-Type: application/json" \
  -d '{"userId": 2, "body": "Check out these cats!", "taggedUserIds": [1]}'

# 4. Check Alice's feed (should see Bob's post because she's tagged)
curl http://localhost:8083/users/1/feed

# 5. Search Alice's feed for "cats"
curl "http://localhost:8083/users/1/feed?search=cats"

# 6. Filter Alice's feed by friend (Bob)
curl "http://localhost:8083/users/1/feed?friendId=2"

# 7. Create another post and like it
curl -X POST http://localhost:8083/posts \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "body": "My own post", "taggedUserIds": []}'

# Check feed again - like/comment counts should update in real-time via events
```

## Database Schema

Feed Service uses H2 in-memory database with these tables:

- `feed_entries` - Main feed entries
- `feed_entry_tagged_users` - Tagged user IDs (ElementCollection)
- `feed_entry_tagged_user_names` - Denormalized user names (ElementCollection)
- `feed_entry_visible_to` - Visibility set (ElementCollection)
- `user_cache` - Cached user information
- `user_friends` - Friend relationships (ElementCollection)

View H2 Console: http://localhost:8085/h2-console
- JDBC URL: `jdbc:h2:mem:feeddb`
- Username: `sa`
- Password: (empty)

## Benefits of This Architecture

### 1. Performance
- Single database query instead of multiple service calls
- No network latency when retrieving feeds
- Optimized indexes on `visibleToUserIds`, `postAuthorId`, `createdAt`

### 2. Resilience
- Feed works even if User Service or Post Service crashes
- No cascading failures
- Eventual consistency means temporary data inconsistencies are acceptable

### 3. Scalability
- Feed database can be scaled independently
- Read model can use different database technology (e.g., ElasticSearch for full-text search)
- Can add read replicas without affecting write services

### 4. Maintainability
- Clear separation of concerns
- Feed logic is isolated in one service
- Easy to understand event flow

## Trade-offs

### Eventual Consistency
- Small delay between post creation and feed appearance
- Acceptable for social media use case (not critical that everyone sees posts instantly)

### Data Duplication
- User names stored in multiple places
- More storage required
- Worth it for the performance and resilience gains

### Complexity
- More moving parts (events, multiple databases)
- Requires understanding of event-driven architecture
- Need to handle event ordering and idempotency in production

## Production Considerations

For production deployment, add:

1. **Event Idempotency**: Handle duplicate events gracefully
2. **Dead Letter Queues**: For failed event processing
3. **Event Replay**: Rebuild materialized view from event log
4. **Monitoring**: Track event processing lag
5. **Caching**: Add Redis for hot feed data
6. **Full-Text Search**: Replace with ElasticSearch for advanced search
7. **Pagination**: Limit feed results (e.g., 50 posts per page)

## Comparison: CQRS vs Saga

| Pattern | Use Case | Feed Service | Post Service |
|---------|----------|--------------|--------------|
| **CQRS** | Separate read/write models | ✅ YES | ❌ NO |
| **Event Sourcing** | Update via events | ✅ YES | ❌ NO |
| **Saga** | Distributed transactions | ❌ NO | ✅ YES (validation) |
| **Orchestration** | Coordinate multiple services | ❌ NO | ✅ YES (create post) |

## Summary

The Feed Service demonstrates **CQRS with Event-Driven Materialized Views**:

- **Query Side**: Fast feed retrieval from denormalized database
- **Event-Driven**: Updates via events from User & Post services
- **Materialized View**: Pre-calculated visibility and denormalized data
- **Eventual Consistency**: Small delay acceptable for massive gains

This is the **correct pattern** for your assignment's feed requirements!
