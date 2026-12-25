# Event-driven social platform

A social network backend built with **Java 17, Spring Boot, RabbitMQ and Spring Cloud**. Users can add friends, publish posts, tag people and search their own feeds.

What happens to old posts when two people stop being friends? The [feed service](feed-service/src/main/java/com/be/feedservice/domain/FeedService.java) removes posts that were visible through the friendship, but keeps posts that explicitly tag the reader. It can make that decision locally because it stores a view of posts, friendships and tags.

## How a post reaches a feed

```mermaid
flowchart TD
    G["API gateway"] -->|"Users and friendships"| U["User service"]
    G -->|"Posts, likes and comments"| P["Post service"]
    G -->|"Read a feed"| F["Feed service"]
    P -->|"Validate user IDs over HTTP"| U
    U -->|"User and friendship events"| Q["RabbitMQ"]
    P -->|"Post and reaction events"| Q
    Q -->|"Update feed entries"| F
    Q -->|"Log notifications"| N["Notification service"]
```

1. The [post service](post-service/src/main/java/com/be/postservice/domain/Postservice.java) runs four steps. It validates the author, validates tagged users, saves the post and publishes a `PostCreatedEvent`.
2. If a step fails, the [saga executor](post-service/src/main/java/com/be/postservice/domain/saga/SagaExecutor.java) calls the completed steps in reverse order. For example, a failed publish call triggers an [attempt to remove the saved post](post-service/src/main/java/com/be/postservice/domain/saga/SavePostStep.java).
3. The [feed listener](feed-service/src/main/java/com/be/feedservice/adapters/messaging/MessageListener.java) handles nine event types. It updates visibility and counts as friendships, posts, likes and comments change. Feed reads use this local view, so a new post can take a moment to appear.
4. The [notification listener](notification-service/src/main/java/com/be/notificationservice/MessageListener.java) logs messages for tags, likes and comments. Email delivery is simulated.

## Run locally

Use JDK 17 and Docker with the Compose plugin. Each Spring Boot application has its own Maven wrapper. From the repository root, start RabbitMQ first.

```bash
docker compose -f middleware/docker-compose.yml up -d
```

Start the registry and wait for [Eureka](http://localhost:8761) to load. Then start the other applications, running **each line in a separate terminal** from the repository root.

```bash
(cd service-registry && sh mvnw spring-boot:run)
(cd user-service && sh mvnw spring-boot:run)
(cd post-service && sh mvnw spring-boot:run)
(cd feed-service && sh mvnw spring-boot:run)
(cd notification-service && sh mvnw spring-boot:run)
(cd api-gateway && sh mvnw spring-boot:run)
```

On Windows, open each module directory and run `.\mvnw.cmd spring-boot:run`. Wait for the services to register before sending requests. The [gateway configuration](api-gateway/src/main/resources/application.properties) routes feed requests before the broader `/users/**` rule.

| Component | Local port | Reference |
| --- | ---: | --- |
| API gateway | 8083 | [Routes](api-gateway/src/main/resources/application.properties) |
| User service | 8081 | [Users and friendships](user-service/src/main/resources/user-service-api.yml) |
| Post service | 8084 | [Posts, comments and likes](post-service/src/main/resources/post-service-api.yml) |
| Feed service | 8085 | [Feed filters](feed-service/src/main/resources/feed-service-api.yml) |
| Notification service | 8082 | [Queue bindings](notification-service/src/main/java/com/be/notificationservice/RabbitMqConfig.java) |
| Eureka | 8761 | [Registry](service-registry/) |
| RabbitMQ | 5672 | [Management UI](http://localhost:15672) on port 15672 |

## Try a tagged post

Create two users through the gateway. The next requests assume that Mina gets ID `1` and Sam gets ID `2`. Substitute the IDs returned by your instance.

```bash
api=http://localhost:8083
curl -sS "$api/users" -H 'Content-Type: application/json' \
  -d '{"name":"Mina","email":"mina@example.com"}'
curl -sS "$api/users" -H 'Content-Type: application/json' \
  -d '{"name":"Sam","email":"sam@example.com"}'
```

Sam tags Mina without adding her as a friend. After the feed consumes the event, Mina should see the post in her search results.

```bash
curl -sS "$api/posts" -H 'Content-Type: application/json' \
  -d '{"userId":2,"body":"Football on Saturday?","taggedUserIds":[1]}'
curl -sS "$api/users/1/feed?search=football"
```

## Tests and further reading

Run the post service tests from the repository root.

```bash
(cd post-service && sh mvnw test)
```

The tests cover [service behaviour](post-service/src/test/java/com/be/postservice/domain/PostserviceUnitTest.java), [JPA persistence](post-service/src/test/java/com/be/postservice/domain/PostDatabaseIntegrationTest.java) and [HTTP responses with MockMvc](post-service/src/test/java/com/be/postservice/domain/PostControllerContractTest.java). For more detail, see the [saga design](design/SAGA-DESIGN.md) and [feed walkthrough](feed-service/README.md).

Stop the Spring Boot processes with Ctrl+C. To stop the broker, run `docker compose -f middleware/docker-compose.yml down`.

---

[![Review Assignment Due Date](https://classroom.github.com/assets/deadline-readme-button-22041afd0340ce965d47ae6ef1cefeee28c7c493a6346c4f15d667ab976d596c.svg)](https://classroom.github.com/a/DADFJ554)
