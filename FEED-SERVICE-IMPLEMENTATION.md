




##  How It Works

### Event-Driven Materialized View

The feed service maintains a **denormalized copy** of data optimized for feed queries:

```
User creates post → Post Service publishes PostCreatedEvent
                 ↓
          Feed Service receives event
                 ↓
     Creates FeedEntry with denormalized data:
     - Post body
     - Author name 
     - Tagged user names
     - Visibility set 
     - Like/comment counts
```

### Event Handlers

**From User Service:**
- `UserCreatedEvent` → Cache user name
- `FriendAddedEvent` → Update friend graph + add friend's posts to feed
- `FriendRemovedEvent` → Remove friend + hide posts (unless tagged)

**From Post Service:**
- `PostCreatedEvent` → Create feed entry with visibility rules
- `PostDeletedEvent` → Delete feed entry
- `LikeAddedEvent` / `CommentAddedEvent` → Increment counters
- `LikeRemovedEvent` / `CommentRemovedEvent` → Decrement counters

---

##  Feed Visibility Rules

A post appears in your feed if:
1. **You created it** (own posts)
2. **Your friend created it** (friends' posts)
3. **You're tagged in it** (tagged posts)

These rules are pre-calculated and stored in `visibleToUserIds` set for fast queries.


### 4. Test the System

#### Step 1: Create Users

```bash
# Create Alice (User ID will be 1)
curl -X POST http://localhost:8083/users \
  -H "Content-Type: application/json" \
  -d '{"name": "Alice", "email": "alice@example.com"}'

# Create Bob (User ID will be 2)
curl -X POST http://localhost:8083/users \
  -H "Content-Type: application/json" \
  -d '{"name": "Bob", "email": "bob@example.com"}'

# Create Charlie (User ID will be 3)
curl -X POST http://localhost:8083/users \
  -H "Content-Type: application/json" \
  -d '{"name": "Charlie", "email": "charlie@example.com"}'
```

#### Step 2: Add Friendships

```bash
# Alice adds Bob as friend
curl -X POST http://localhost:8083/users/1/friends \
  -H "Content-Type: application/json" \
  -d '{"friendId": 2}'

# Alice adds Charlie as friend
curl -X POST http://localhost:8083/users/1/friends \
  -H "Content-Type: application/json" \
  -d '{"friendId": 3}'

# Bob adds Charlie as friend
curl -X POST http://localhost:8083/users/2/friends \
  -H "Content-Type: application/json" \
  -d '{"friendId": 3}'
```

#### Step 3: Create Posts

```bash
# Bob creates a post and tags Alice (Post ID will be 1)
curl -X POST http://localhost:8083/posts \
  -H "Content-Type: application/json" \
  -d '{"userId": 2, "body": "Check out these cute cats!", "taggedUserIds": [1]}'

# Charlie creates a post (Post ID will be 2)
curl -X POST http://localhost:8083/posts \
  -H "Content-Type: application/json" \
  -d '{"userId": 3, "body": "Beautiful sunset at the beach", "taggedUserIds": []}'

# Alice creates her own post (Post ID will be 3)
curl -X POST http://localhost:8083/posts \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "body": "Having a great day!", "taggedUserIds": [2, 3]}'
```

#### Step 4: Add Likes to Posts

```bash
# Alice likes Bob's post (postId=1)
curl -X POST http://localhost:8083/posts/1/likes \
  -H "Content-Type: application/json" \
  -d '{"userId": 1}'

# Charlie also likes Bob's post
curl -X POST http://localhost:8083/posts/1/likes \
  -H "Content-Type: application/json" \
  -d '{"userId": 3}'

# Bob likes Charlie's post (postId=2)
curl -X POST http://localhost:8083/posts/2/likes \
  -H "Content-Type: application/json" \
  -d '{"userId": 2}'

# Unlike example: Alice unlikes Bob's post
curl -X DELETE "http://localhost:8083/posts/1/likes?userId=1"
```

#### Step 5: Add Comments to Posts

```bash
# Alice comments on Bob's post (postId=1)
curl -X POST http://localhost:8083/posts/1/comments \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "content": "Adorable cats! Where did you find them?"}'

# Charlie also comments on Bob's post
curl -X POST http://localhost:8083/posts/1/comments \
  -H "Content-Type: application/json" \
  -d '{"userId": 3, "content": "So cute! I want one!"}'

# Bob comments on Charlie's post (postId=2)
curl -X POST http://localhost:8083/posts/2/comments \
  -H "Content-Type: application/json" \
  -d '{"userId": 2, "content": "Amazing photo! Which beach is this?"}'

# Delete comment example (replace commentId with actual ID from logs)
# curl -X DELETE "http://localhost:8083/comments/1?userId=1"
```

#### Step 6: Query Feeds and Verify Updates

```bash
# Check Alice's feed (should see all 3 posts with like/comment counts)
curl http://localhost:8083/users/1/feed

# Expected output shows:
# - Post 1 (Bob's cats): likeCount=1 (Charlie's like), commentCount=2
# - Post 2 (Charlie's sunset): likeCount=1, commentCount=1
# - Post 3 (Alice's own): likeCount=0, commentCount=0

# Search feed for "cats"
curl "http://localhost:8083/users/1/feed?search=cats"

# Filter by friend (Bob's posts only)
curl "http://localhost:8083/users/1/feed?friendId=2"

# Filter by tagged user (posts where Charlie is tagged)
curl "http://localhost:8083/users/1/feed?taggedUserId=3"
```

#### Step 7: Test Real-time Feed Updates

```bash
# Add another like to Bob's post
curl -X POST http://localhost:8083/posts/1/likes \
  -H "Content-Type: application/json" \
  -d '{"userId": 1}'

# Immediately check feed - likeCount should be updated to 2
curl http://localhost:8083/users/1/feed | grep -A 10 "cats"

# Add another comment
curl -X POST http://localhost:8083/posts/1/comments \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "content": "I changed my mind, these are the best cats ever!"}'

# Check feed again - commentCount should be updated to 3
curl http://localhost:8083/users/1/feed | grep -A 10 "cats"
```

#### Step 8: Test Friend Removal Impact

```bash
# Alice removes Bob as friend
curl -X DELETE http://localhost:8083/users/1/friends/2

# Check Alice's feed - Bob's post should still appear (Alice is tagged)
curl http://localhost:8083/users/1/feed

# Charlie removes Alice as friend
curl -X DELETE http://localhost:8083/users/3/friends/1

# Check Charlie's feed - Alice's post should disappear (Charlie was tagged, not author)
curl http://localhost:8083/users/3/feed
```

#### Step 9: Verify Notification Service

Check the notification-service logs to see email notifications being triggered:

```bash
# View notification-service terminal output for:
# - "POST CREATED NOTIFICATION" when posts are created
# - "LIKE NOTIFICATION" when posts are liked
# - "COMMENT NOTIFICATION" when comments are added
```

---

#**# 🗄️ Database

Feed Service uses **H2 in-memory database**:

**Tables:**
- `feed_entries` - Denormalized feed entries
- `feed_entry_tagged_users` - Tagged user IDs
- `feed_entry_tagged_user_names` - Denormalized names
- `feed_entry_visible_to` - Visibility set
- `user_cache` - Cached user information
- `user_friends` - Friend relationships

**Access H2 Console:**
- URL: http://localhost:8085/h2-console
- JDBC URL: `jdbc:h2:mem:feeddb`
- Username: `sa`
- Password: (empty)

---

## ⚡ Benefits of This Design**

### Performance
- **Single query** instead of multiple service calls
- **Optimized indexes** on visibility, author, timestamp
- **Denormalized data** avoids joins (got tired of them from data management course lol)

### Resilience
- Feed works even if other services are down
- No cascading failures
- Eventual consistency acceptable for social media

### Maintainability
- Clear separation of concerns
- Event-driven architecture
- Easy to understand data flow


