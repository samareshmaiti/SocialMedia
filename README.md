# Social Media Platform --- Microservices Architecture

A scalable social media platform built using **Java, Spring Boot, Spring
Security, PostgreSQL, Redis, and Apache Kafka**.

The platform follows a microservices architecture in which each service
owns its business logic and data. Services communicate through REST APIs
for synchronous operations and Kafka events for asynchronous workflows.

The repository currently contains:

-   **Auth Service** --- authentication, authorization, JWTs, and
    session management.
-   **Profile Service** --- user profile creation, profile management,
    and privacy settings.

Other services are part of the development roadmap.

------------------------------------------------------------------------

## Contents

1.  [Architecture](#architecture)
2.  [Architecture Principles](#architecture-principles)
3.  [Services](#services)
4.  [User Registration Workflow](#user-registration-workflow)
5.  [Event-Driven Communication](#event-driven-communication)
6.  [Security Architecture](#security-architecture)
7.  [Technology Stack](#technology-stack)
8.  [Getting Started](#getting-started)
9.  [Configuration](#configuration)
10. [API Overview](#api-overview)
11. [Database Design and Ownership](#database-design-and-ownership)
12. [Repository Structure](#repository-structure)
13. [Development Roadmap](#development-roadmap)
14. [Cross-Cutting Concerns](#cross-cutting-concerns)
15. [Troubleshooting](#troubleshooting)

------------------------------------------------------------------------

## Architecture

The platform uses independent Spring Boot applications backed by
separate databases.

``` mermaid
flowchart TB
    CLIENT[Web / Mobile Client]
    GW[API Gateway - Planned]
    AUTH[Auth Service :8010]
    PROFILE[Profile Service :8011]
    POST[Post Service - Planned]
    SOCIAL[Social Graph Service - Planned]
    MEDIA[Media Service - Planned]
    FEED[Feed Service - Planned]
    ENGAGEMENT[Engagement Service - Planned]
    NOTIFICATION[Notification Service - Planned]
    MESSAGING[Messaging Service - Planned]
    AUTHDB[(PostgreSQL<br/>auth-service-gbl)]
    PROFILEDB[(PostgreSQL<br/>user-profile-service)]
    REDIS[(Redis)]
    KAFKA{{Apache Kafka}}

    CLIENT --> GW
    GW --> AUTH
    GW --> PROFILE
    GW -.-> POST
    GW -.-> SOCIAL
    GW -.-> MEDIA
    GW -.-> FEED
    GW -.-> ENGAGEMENT
    GW -.-> NOTIFICATION
    GW -.-> MESSAGING

    AUTH --> AUTHDB
    AUTH --> REDIS
    PROFILE --> PROFILEDB

    AUTH -->|user.registered.v1| KAFKA
    KAFKA -->|user.registered.v1| PROFILE
    PROFILE -->|user.profile-ack.v1| KAFKA
    KAFKA -->|user.profile-ack.v1| AUTH

    KAFKA -.-> POST
    KAFKA -.-> SOCIAL
    KAFKA -.-> FEED
    KAFKA -.-> ENGAGEMENT
    KAFKA -.-> NOTIFICATION
```

### Service communication

**Synchronous communication --- REST**

Used when an immediate response is required, for example login, fetching
a profile, updating profile information, and following or unfollowing
another user.

**Asynchronous communication --- Kafka**

Used when a service needs to notify other services about a business
event without waiting for them to finish processing it. Examples include
registration, profile creation, post creation, likes, comments, and
notifications.

### Database isolation

Each microservice owns its database. Services must never directly query
another service's database. Cross-service relationships use identifiers
such as `userId`, not database foreign keys.

------------------------------------------------------------------------

## Architecture Principles

1.  **Database per service:** Each service owns and controls its
    persistence.
2.  **Loose coupling:** Services communicate through APIs and versioned
    events.
3.  **Independent deployment:** Each service can be built and deployed
    independently.
4.  **Eventual consistency:** Asynchronous workflows may take time to
    complete.
5.  **Idempotent consumers:** Duplicate Kafka deliveries must not
    duplicate business operations.
6.  **Secure communication:** JWT validation and service-specific
    authorization protect APIs.
7.  **Fault tolerance:** Outbox, Inbox, retries, and dead-letter topics
    help handle failures.
8.  **Local ownership of contracts:** Each service maintains its own
    event DTOs or uses a deliberately versioned shared contract.

------------------------------------------------------------------------

## Services

### 1. Auth Service

**Directory:** `Authservice-with-Jwt-and-redis-for-session-management`\
**Port:** `8010`

**Responsibility:** Identity, authentication, authorization, and session
management.

Features:

-   User registration, login, logout, and logout from all devices.
-   JWT access-token generation using RS256 and an RSA key pair.
-   Refresh-token storage in Redis with rotation and reuse detection.
-   Access-token revocation tracking.
-   Password reset and recovery.
-   Welcome and password-reset emails using Spring Mail and Thymeleaf.
-   Transactional Outbox for publishing registration events.
-   Kafka consumer for profile acknowledgements.
-   Profile provisioning status tracking.

The Auth Service is the source of truth for authentication and
credentials. The Profile Service must never store passwords or issue
authentication tokens.

### 2. Profile Service

**Directory:** `Profile-service-for-user-profile-management`\
**Port:** `8011`

**Responsibility:** User profile information and profile visibility.

Features:

-   Profile creation from registration events.
-   Profile retrieval and updates.
-   Public profile lookup by username.
-   Profile search.
-   Profile privacy settings.
-   Avatar and cover-image references.
-   Administrative profile lookup.
-   Kafka registration-event consumer.
-   Inbox-based duplicate event protection.
-   Transactional Outbox for profile acknowledgements.
-   Dead-letter handling for failed event processing.

------------------------------------------------------------------------

## User Registration Workflow

Registration is an asynchronous, event-driven workflow.

``` mermaid
sequenceDiagram
    participant C as Client
    participant A as Auth Service
    participant DB1 as Auth PostgreSQL
    participant K as Kafka
    participant P as Profile Service
    participant DB2 as Profile PostgreSQL

    C->>A: POST /v1/api/auth/register
    A->>DB1: Save user (PENDING)
    A->>DB1: Save registration Outbox event
    A-->>C: Registration response + tokens

    Note over A,DB1: Both writes occur in one transaction

    A->>DB1: Outbox publisher claims pending event
    A->>K: Publish user.registered.v1

    K->>P: Deliver registration event
    P->>DB2: Insert Inbox record
    P->>DB2: Create profile
    P->>DB2: Save ACK Outbox event

    Note over P,DB2: Inbox, profile and ACK Outbox are transactional

    P->>K: Publish user.profile-ack.v1
    K->>A: Deliver profile acknowledgement
    A->>DB1: Update profile_status
```

### Step-by-step workflow

1.  The client calls `POST /v1/api/auth/register`.
2.  The Auth Service validates and normalizes registration data.
3.  The password is encoded using BCrypt.
4.  The Auth Service saves the user with `profile_status = PENDING`.
5.  A `user.registered.v1` event is saved in the Auth Outbox in the same
    database transaction.
6.  Registration returns the authentication response.
7.  The Outbox publisher asynchronously publishes the event to Kafka.
8.  The Profile Service consumes the event.
9.  The Inbox table prevents duplicate processing.
10. The Profile Service creates the profile and saves a profile
    acknowledgement in its own Outbox.
11. The Profile Outbox publisher publishes `user.profile-ack.v1`.
12. The Auth Service consumes the acknowledgement and updates the user's
    profile status.

### Why use the Outbox pattern?

A direct Kafka publish inside a database transaction can create
inconsistent states. For example, PostgreSQL may commit successfully
while Kafka publishing fails. The user then exists, but the registration
event was never delivered.

The transactional Outbox solves this by storing the business change and
event record in the same database transaction. A separate publisher
sends pending events to Kafka.

### Why use the Inbox pattern?

Kafka can deliver a message more than once. The Inbox pattern prevents
the same event from creating duplicate profiles.

A typical Inbox uniqueness constraint is:

``` sql
UNIQUE (consumer_name, event_id)
```

The Inbox record and the business operation must be committed in the
same transaction.

### Delivery guarantees

The Outbox publisher provides at-least-once delivery. A message may be
published successfully but the publisher may fail before marking its
Outbox record as published.

Therefore:

-   Duplicate event delivery is possible.
-   Consumers must be idempotent.
-   Inbox deduplication is required.
-   Kafka producer idempotence is useful but does not replace Outbox or
    Inbox.

------------------------------------------------------------------------

## Event-Driven Communication

### Current Kafka topics

  -----------------------------------------------------------------------------
Topic                   Producer          Consumer          Purpose
  ----------------------- ----------------- ----------------- -----------------
`user.registered.v1`    Auth Service      Profile Service   Request profile
creation

`user.profile-ack.v1`   Profile Service   Auth Service      Report profile
creation result
  -----------------------------------------------------------------------------

### Dead-letter topics

Source topic            Dead-letter topic
  ----------------------- ---------------------------
`user.registered.v1`    `user.registered.v1.dlt`
`user.profile-ack.v1`   `user.profile-ack.v1.dlt`

Dead-letter topics hold messages that cannot be processed after the
configured retry and recovery policy.

DLT records should preserve useful diagnostic metadata, including
original topic, partition, offset, event identifier when available,
original payload, exception details, and failure timestamp.

Business-level rejection is different from technical message-processing
failure. For example, a profile creation rejection should normally
result in a `REJECTED` acknowledgement, not automatically a DLT event.

### Consumer groups

  ---------------------------------------------------------------------------
Service                             Consumer group
  ----------------------------------- ---------------------------------------
Profile Service registration        `profile-service-registration-events`
consumer

Auth Service profile ACK consumer   `auth-service-profile-acks`
---------------------------------------------------------------------------

Every independent logical consumer should have its own consumer group.

### Event naming convention

Use versioned topic names:

``` text
<domain>.<event>.v<version>
```

Examples:

``` text
user.registered.v1
user.profile-ack.v1
post.created.v1
post.deleted.v1
user.followed.v1
user.unfollowed.v1
```

Event payloads should contain stable identifiers, timestamps,
correlation identifiers, and only the information consumers need. Use
JSON with an explicit event contract. Avoid relying on Java class names
or Java type headers across services.

Example conceptual event:

``` json
{
  "eventId": "event-uuid",
  "eventType": "USER_REGISTERED",
  "eventVersion": 1,
  "occurredAt": "2026-12-02T10:00:00Z",
  "correlationId": "registration-uuid",
  "payload": {
    "userId": "user-uuid",
    "username": "example_user",
    "email": "user@example.com"
  }
}
```

This is an illustrative contract; the actual DTO and serialized payload
must match the producer and consumer implementations.

------------------------------------------------------------------------

## Security Architecture

### JWT authentication

The Auth Service is the central identity and token-issuing authority.

It uses RSA asymmetric signing:

-   Auth Service: RSA private key for signing.
-   Auth Service: RSA public key for verification.
-   Other services: RSA public key only.

Recommended algorithm: `RS256`. A 3072-bit RSA key is a reasonable
starting point.

JWTs are signed, not encrypted. Do not put passwords, secrets, or
confidential personal information in token claims.

### Access tokens

Access tokens should be short-lived. A recommended starting point is
10--15 minutes.

Each downstream service validates the token locally. Validation should
include:

-   Signature.
-   Expiration.
-   Issuer.
-   Expected token type.
-   Expected signing algorithm.
-   Audience, if audience validation is part of the configured contract.

Authorization must be enforced separately from authentication.

### Refresh tokens

Refresh tokens have a longer lifetime and are managed by the Auth
Service.

The refresh workflow should:

1.  Validate the refresh-token signature and type.
2.  Extract the token identifier and session identifier.
3.  Verify that the token is still active in Redis.
4.  Atomically consume the old refresh-token identifier.
5.  Generate a new access token and refresh token.
6.  Store the new refresh-token identifier.
7.  Detect reuse of an already consumed token and revoke the relevant
    session or token family according to policy.

Store refresh-token identifiers or hashes rather than storing raw
refresh tokens unnecessarily.

### Redis responsibilities

Redis is used by the Auth Service for:

-   Refresh-token session storage.
-   Refresh-token rotation.
-   Session revocation.
-   Access-token revocation tracking.

PostgreSQL remains the persistent source of truth for user identity and
account information.

### Important security rules

-   Never commit private JWT keys.
-   Never log passwords or raw JWTs.
-   Never trust a role supplied by a public registration or login
    request.
-   Assign the default registration role on the server.
-   Derive user identity from the authenticated principal on
    self-service endpoints.
-   Keep the private signing key exclusively within the Auth Service.
-   Use HTTPS in production.
-   Keep secrets in environment variables or a secret manager.

------------------------------------------------------------------------

## Technology Stack

Area                        Technology
  --------------------------- ---------------------------------------------------
Language                    Java 21
Framework                   Spring Boot 4.x
Security                    Spring Security
Persistence                 Spring Data JPA / Hibernate
Database                    PostgreSQL
Cache and session storage   Redis
Redis client                Lettuce
Messaging                   Apache Kafka
Event reliability           Transactional Outbox / Inbox / DLT
JWT                         JJWT 0.12.6, RS256
Password hashing            BCrypt
API documentation           springdoc-openapi / Swagger UI
Email                       Spring Mail
Email templates             Thymeleaf
Build tool                  Maven
Containers                  Docker
Orchestration               Kubernetes (planned or configured in `infra/k8s`)
CI/CD                       GitHub Actions

------------------------------------------------------------------------

## Getting Started

### Prerequisites

Install the following:

-   Java 21 or newer.
-   Maven 3.9 or newer, or use the included Maven wrapper.
-   Docker.
-   PostgreSQL.
-   Redis.
-   Apache Kafka.

Check Java and Maven:

``` bash
java -version
mvn -version
```

### 1. Start infrastructure

For local development, Redis, PostgreSQL, and Kafka can run in Docker.

Example Redis:

``` bash
docker run -d \
  --name social-redis \
  -p 6379:6379 \
  redis:7
```

Example Kafka:

``` bash
docker run -d \
  --name social-kafka \
  -p 9092:9092 \
  apache/kafka:latest
```

For Kafka, ensure the broker's advertised listener is reachable from the
host machine at `localhost:9092`.

For a repeatable development environment, prefer a Docker Compose
configuration with explicit Kafka listener and persistence settings.

Check Redis:

``` bash
docker exec -it social-redis redis-cli ping
```

Expected output:

``` text
PONG
```

### 2. Create PostgreSQL databases

Connect to PostgreSQL:

``` bash
psql -U postgres
```

Create the databases:

``` sql
CREATE DATABASE "auth-service-gbl";
CREATE DATABASE "user-profile-service";
```

### 3. Generate JWT RSA keys

Generate an RSA private key in PKCS#8 format:

``` bash
mkdir -p ~/authkeys
cd ~/authkeys

openssl genpkey \
  -algorithm RSA \
  -pkeyopt rsa_keygen_bits:3072 \
  -out jwt-private.pem
```

Generate the public key:

``` bash
openssl rsa \
  -pubout \
  -in jwt-private.pem \
  -out jwt-public.pem
```

Expected formats:

``` text
-----BEGIN PRIVATE KEY-----
```

and:

``` text
-----BEGIN PUBLIC KEY-----
```

The Auth Service signs access and refresh tokens with the private key.
Services validating JWTs receive only the public key.

**Never commit either key to Git.** Use secure secret or key management
in production.

### 4. Configure the services

Create the appropriate `application.properties` or `application.yml` for
each service. See [Configuration](#configuration).

### 5. Run the Auth Service

``` bash
cd Authservice-with-Jwt-and-redis-for-session-management
./mvnw spring-boot:run
```

Auth Service: `http://localhost:8010`

### 6. Run the Profile Service

Open another terminal:

``` bash
cd Profile-service-for-user-profile-management
./mvnw spring-boot:run
```

Profile Service: `http://localhost:8011`

### 7. Open Swagger UI

Auth Service:

``` text
http://localhost:8010/swagger-ui.html
```

Profile Service:

``` text
http://localhost:8011/swagger-ui.html
```

The actual Swagger URL can depend on the springdoc configuration.

### 8. Test registration

Call:

``` http
POST /v1/api/auth/register
```

After successful registration:

1.  The Auth Service creates the user.
2.  The user initially has `profile_status = PENDING`.
3.  The registration event is published through the Outbox.
4.  The Profile Service creates the profile.
5.  The Profile Service publishes an acknowledgement.
6.  The Auth Service updates `profile_status` to `CREATED` or `FAILED`.

Profile creation is asynchronous, so the status may not change
immediately.

------------------------------------------------------------------------

## Configuration

Keep local configuration files containing secrets out of Git. Use
environment variables for credentials and sensitive settings.

### Auth Service --- example configuration

``` properties
# Server
server.port=8010

# PostgreSQL
spring.datasource.url=${AUTH_DB_URL:jdbc:postgresql://localhost:5432/auth-service-gbl}
spring.datasource.username=${AUTH_DB_USERNAME}
spring.datasource.password=${AUTH_DB_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver

# JPA
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

# Redis
spring.data.redis.host=${REDIS_HOST:localhost}
spring.data.redis.port=${REDIS_PORT:6379}
spring.data.redis.timeout=2s
spring.data.redis.connect-timeout=2s

# Kafka
spring.kafka.bootstrap-servers=${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
spring.kafka.consumer.group-id=auth-service-profile-acks
spring.kafka.consumer.auto-offset-reset=earliest

# Email
spring.mail.host=${MAIL_HOST:smtp.gmail.com}
spring.mail.port=${MAIL_PORT:587}
spring.mail.username=${MAIL_USERNAME}
spring.mail.password=${MAIL_PASSWORD}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true

# JWT
jwt.issuer=${JWT_ISSUER}
jwt.auth-token-ttl=15m
jwt.refresh-token-ttl=1440m
jwt.private-key-location=${JWT_PRIVATE_KEY_LOCATION:file:/path/to/jwt-private.pem}
jwt.public-key-location=${JWT_PUBLIC_KEY_LOCATION:file:/path/to/jwt-public.pem}
```

### Profile Service --- example configuration

``` properties
# Server
server.port=8011

# PostgreSQL
spring.datasource.url=${PROFILE_DB_URL:jdbc:postgresql://localhost:5432/user-profile-service}
spring.datasource.username=${PROFILE_DB_USERNAME}
spring.datasource.password=${PROFILE_DB_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver

# JPA
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

# Kafka
spring.kafka.bootstrap-servers=${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
spring.kafka.consumer.group-id=profile-service-registration-events
spring.kafka.consumer.auto-offset-reset=earliest

# JWT public key
jwt.issuer=${JWT_ISSUER}
jwt.public-key-location=${JWT_PUBLIC_KEY_LOCATION:file:/path/to/jwt-public.pem}
```

These are example property names. Ensure they match the actual
`@ConfigurationProperties` or `@Value` declarations in each service.

### Configuration recommendations

-   Use a unique Kafka consumer group for each logical consumer.
-   Do not share database credentials between services.
-   Do not distribute the Auth Service's private JWT key.
-   Keep `spring.jpa.hibernate.ddl-auto=update` for local development
    only.
-   Use schema migrations or controlled SQL scripts and
    `ddl-auto=validate` for production.
-   Use environment variables or a secret manager for all credentials.
-   Use separate profiles for local, test, staging, and production
    environments.

------------------------------------------------------------------------

## API Overview

The following is the planned/current API surface based on the project
design. Confirm exact paths and HTTP methods against the controller
mappings before treating this list as an API contract.

### Auth Service

Base path: `/v1/api/auth`

Method   Endpoint            Purpose
  -------- ------------------- ---------------------------------------
POST     `/register`         Register a user and receive tokens
POST     `/login`            Authenticate a user
POST     `/refresh`          Rotate refresh and access tokens
POST     `/logout`           Revoke the current session
POST     `/logout-all`       Revoke all user sessions
POST     `/invalidate`       Invalidate a token
POST     `/password-reset`   Initiate or perform password recovery

### Profile Service

Base path: `/api/v1/profiles`

Method   Endpoint                  Purpose
  -------- ------------------------- -------------------------------------
GET      `/me`                     Retrieve the current user's profile
PATCH    `/me`                     Update the current user's profile
PATCH    `/me/avatar`              Update avatar reference
DELETE   `/me/avatar`              Remove avatar reference
PATCH    `/me/cover`               Update cover-image reference
DELETE   `/me/cover`               Remove cover-image reference
PATCH    `/me/privacy`             Change profile visibility
GET      `/public/{username}`      Retrieve a public profile
GET      `/search`                 Search profiles
GET      `/admin/users/{userId}`   Admin profile lookup
GET      `/admin/search`           Admin profile search

### API security

Self-service endpoints must derive the authenticated user's identity
from the JWT principal. Do not accept a client-provided `userId` as the
identity for `/me` operations.

Public profile responses should not expose private contact information.

------------------------------------------------------------------------

## Database Design and Ownership

### Auth Service database

The Auth Service owns:

-   User identity.
-   Username and email.
-   Password hash.
-   Account status.
-   Roles and authorization-related data.
-   Profile provisioning status.
-   Refresh-token/session state where persisted.
-   Registration Outbox.
-   Profile acknowledgement Inbox.

Example conceptual user fields:

``` text
id
full_name
username
password
email
phone_no
address
role
status
profile_status
created_at
```

Passwords must be stored as BCrypt hashes, never as plain text.

### Profile Service database

The Profile Service owns:

-   Profile ID.
-   User ID from Auth.
-   Display name.
-   Username.
-   Bio.
-   Website.
-   Location.
-   Avatar URL.
-   Cover-image URL.
-   Profile visibility.
-   Creation and update timestamps.
-   Registration Inbox.
-   Profile acknowledgement Outbox.

Example conceptual profile fields:

``` text
id
user_id
username
display_name
full_name
bio
website
location
avatar_url
cover_image_url
visibility
created_at
updated_at
```

### Data ownership rules

-   Auth Service owns credentials and authentication.
-   Profile Service owns profile details.
-   Social Graph Service will own follow, block, and relationship
    information.
-   Post Service will own posts.
-   Engagement Service will own likes, comments, and reactions.
-   Media Service will own media metadata and upload workflows.
-   Feed Service will own timeline projections.

Avoid cross-service foreign keys. Use stable UUID identifiers and events
to maintain relationships.

------------------------------------------------------------------------

## Repository Structure

``` text
.
├── Authservice-with-Jwt-and-redis-for-session-management/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   └── test/
│   ├── pom.xml
│   └── README.md
│
├── Profile-service-for-user-profile-management/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   └── test/
│   ├── pom.xml
│   └── README.md
│
├── infra/
│   └── k8s/
│
├── .github/
│   └── workflows/
│
└── README.md
```

The structure above is illustrative. Keep the actual repository layout
synchronized with the files committed to Git.

------------------------------------------------------------------------

## Development Roadmap

The following services are planned extensions of the current platform.

### Phase 1 --- Minimum Viable Social Network

  -----------------------------------------------------------------------
Service                 Responsibility          Suggested storage /
technology
  ----------------------- ----------------------- -----------------------
API Gateway             Routing, rate limiting, Spring Cloud Gateway
CORS, authentication    
entry point

Social Graph Service    Follow, unfollow,       PostgreSQL
block, mute, followers  
and following

Media Service           Image/video upload,     S3 or MinIO +
thumbnails, signed URLs PostgreSQL

Post Service            Create, edit, delete    PostgreSQL
posts, hashtags,        
mentions, visibility

Engagement Service      Likes, comments,        PostgreSQL + Redis
reactions, counters

Feed Service            Home timeline and feed  Redis + PostgreSQL
generation

Notification Service    In-app, push, and email PostgreSQL +
notifications           WebSocket/SSE
  -----------------------------------------------------------------------

Suggested implementation order:

1.  Social Graph Service.
2.  Media Service.
3.  Post Service.
4.  Engagement Service.
5.  Feed Service.
6.  Notification Service.
7.  API Gateway.

### Phase 2 --- Engagement and Discovery

  -----------------------------------------------------------------------
Service                 Responsibility          Suggested technology
  ----------------------- ----------------------- -----------------------
Search Service          Search users, posts,    Elasticsearch /
and hashtags            OpenSearch

Messaging Service       Direct and group chat,  WebSocket +
read receipts, presence MongoDB/Cassandra +
Redis

Moderation Service      Reports, content        PostgreSQL
review, automated       
moderation

Recommendation Service  Suggested accounts,     Kafka Streams / batch
trending posts,         processing
hashtags
  -----------------------------------------------------------------------

### Phase 3 --- Operations and Growth

  -----------------------------------------------------------------------
Service                             Responsibility
  ----------------------------------- -----------------------------------
Admin Service                       User administration, moderation,
audit logs

Analytics Service                   Usage metrics, activity tracking,
growth analytics

Stories Service                     Expiring content and temporary
media

Advertising Service                 Campaigns, targeting, and ad
analytics (optional)
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## Cross-Cutting Concerns

### 1. Event contracts

Maintain versioned event contracts.

Recommended options:

-   JSON with explicit versioned DTOs.
-   Avro with Schema Registry.
-   Protobuf with Schema Registry.

Avoid coupling consumers to producer implementation classes.

### 2. Outbox and Inbox

Every service that publishes important domain events should use a
transactional Outbox.

Consumers should use an Inbox or equivalent idempotency mechanism.

Do not assume Kafka's producer idempotence prevents all duplicate
business processing.

### 3. Error handling

Use a consistent error response format. Spring's `ProblemDetail` can be
used to implement RFC 9457-style HTTP problem responses.

Include:

-   Error code.
-   Human-readable message.
-   Request path.
-   Timestamp.
-   Correlation ID.

Do not expose internal exception messages or sensitive implementation
details to clients.

### 4. Observability

Recommended tools:

-   Spring Boot Actuator.
-   Micrometer.
-   Prometheus.
-   Grafana.
-   OpenTelemetry.
-   Distributed tracing.

Include correlation IDs in HTTP requests and Kafka event headers where
appropriate.

### 5. Testing

Test type           Purpose
  ------------------- ------------------------------------------------
Unit tests          Validate individual business rules
Repository tests    Validate JPA queries and persistence
Integration tests   Validate service integration
Kafka tests         Validate event publishing and consumption
Contract tests      Validate producer/consumer event compatibility
Security tests      Validate authentication and authorization
End-to-end tests    Validate complete user workflows

Use Testcontainers for PostgreSQL, Kafka, and Redis integration tests
where practical.

### 6. Deployment

Each microservice should have:

-   Its own Maven build.
-   Its own Docker image.
-   Its own configuration and secrets.
-   Its own deployment lifecycle.
-   Health and readiness checks.
-   Resource requests and limits.
-   Logging and metrics.

Kubernetes can manage service deployment, scaling, configuration, and
health checks.

### 7. Reliability

For Kafka consumers and publishers:

-   Configure retries with backoff.
-   Use dead-letter topics for exhausted technical failures.
-   Monitor consumer lag.
-   Monitor Outbox backlog and age.
-   Use `acks=all` and producer idempotence.
-   Keep event processing idempotent.
-   Avoid long-running database transactions while waiting for Kafka.

------------------------------------------------------------------------

## Troubleshooting

### Auth Service cannot connect to PostgreSQL

Check:

``` bash
pg_isready -h localhost -p 5432
```

Verify the database URL, username, password, and database existence.

### Auth Service cannot connect to Redis

Check the Redis container:

``` bash
docker ps
```

Then:

``` bash
docker exec -it social-redis redis-cli ping
```

Expected output:

``` text
PONG
```

If the Spring Boot application runs directly on your host machine,
configure Redis as:

``` properties
spring.data.redis.host=localhost
spring.data.redis.port=6379
```

If it runs inside Docker Compose, use the Redis service name as the
hostname instead of `localhost`.

### Kafka events are not being consumed

Check:

-   Kafka broker availability.
-   `spring.kafka.bootstrap-servers`.
-   Topic existence.
-   Consumer group IDs.
-   Consumer listener configuration.
-   Partition assignment.
-   Consumer lag.
-   Dead-letter topics.

For local Kafka, ensure advertised listeners are reachable from the
machine running Spring Boot.

### User is registered but profile remains PENDING

Check the workflow in this order:

1.  Confirm the user record exists in the Auth database.
2.  Confirm the registration Outbox record exists.
3.  Confirm the Outbox publisher is running.
4.  Confirm the event reached `user.registered.v1`.
5.  Check the Profile Service consumer logs.
6.  Check the Profile Service Inbox and profile tables.
7.  Check its ACK Outbox.
8.  Confirm `user.profile-ack.v1` was published.
9.  Check the Auth Service acknowledgement consumer.
10. Inspect the relevant DLT if the event was recovered after failed
    processing.

### Login returns Bad Credentials

Check:

-   Whether the normalized username exists in the Auth database.
-   Whether the login request sends the correct username field.
-   Whether the stored password is a BCrypt hash.
-   Whether `passwordEncoder.matches(rawPassword, storedHash)` returns
    true.
-   Whether the active `UserDetailsService` uses the expected repository
    and database.
-   Whether the user account is enabled.
-   Whether a stale bearer token is being sent with the login request.

Never log the raw password or stored password hash while debugging.

------------------------------------------------------------------------

## Project Status

Component                     Status
  ----------------------------- ---------------------------------
Auth Service                  Implemented / under development
Profile Service               Implemented / under development
Registration event workflow   Implemented / under development
API Gateway                   Planned
Social Graph Service          Planned
Media Service                 Planned
Post Service                  Planned
Engagement Service            Planned
Feed Service                  Planned
Notification Service          Planned
Messaging Service             Planned
Search Service                Planned
Moderation Service            Planned

Update these statuses as features are completed and tested.

------------------------------------------------------------------------

## License

Add your preferred open-source license before distributing this project
publicly.

------------------------------------------------------------------------

## Contribution

Contributions and suggestions are welcome.

When adding a new microservice:

1.  Define its business responsibility.
2.  Give it an independent database.
3.  Define its REST API and event contracts.
4.  Implement security and authorization.
5.  Add Outbox and Inbox handling where required.
6.  Add unit and integration tests.
7.  Add Docker and deployment configuration.
8.  Document the service in this README.
