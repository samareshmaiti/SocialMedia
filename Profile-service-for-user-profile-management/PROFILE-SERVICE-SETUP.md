# Profile Service integration notes

## Environment variables

Required in production:
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
- `KAFKA_BOOTSTRAP_SERVERS`
- `JWT_PUBLIC_KEY_LOCATION` (Auth Service RS256 public key only)
- `JWT_ISSUER` (must exactly match Auth Service issuer)

For SASL Kafka, set `KAFKA_SECURITY_PROTOCOL=SASL_SSL`, `KAFKA_SASL_MECHANISM=SCRAM-SHA-512` and provide a deployment-specific `spring.kafka.properties.sasl.jaas.config` through secret-backed configuration. Do not commit credentials.

## Topics

Profile Service consumes `user.registered.v1`, writes ACKs to `user.profile-ack.v1` through its DB outbox, and consumes `user.registered.v1.dlt` for persistence. Auth Service must consume `user.profile-ack.v1` and own `user.profile-ack.v1.dlt`.

Create `user.registered.v1` and its DLT with the same partition count. `app.kafka.topic-partitions` must equal or exceed the source topic partition count. In production, use a replication factor supported by the cluster and create topics administratively rather than relying on auto topic creation.

## Transactions and delivery

`RegistrationEventHandlerImpl.handle` is the transaction boundary. Inbox insert, profile creation, and ACK outbox insert commit or roll back together. The Kafka listener returns only after this method completes. Kafka delivery is at-least-once; Auth's ACK Inbox must deduplicate by `(consumer_name,event_id)`.

Outbox publication is also at-least-once. A crash after Kafka acknowledges a send but before `PUBLISHED` is committed can cause a duplicate ACK; Auth Inbox deduplication is required.

## API

- `GET /api/v1/profiles/me` — authenticated user profile
- `PATCH /api/v1/profiles/me` — update authenticated user's profile
- `GET /api/v1/profiles/{userId}` — `ROLE_ADMIN` only

The JWT subject must be the same username used in the registration event. Role claims are normalized to `ROLE_...` by the filter. Adjust the mapping if Auth Service emits a different role convention.

## Database

Apply `database/profile-service-schema.sql` to an existing database, then use `spring.jpa.hibernate.ddl-auto=validate`. No Flyway or JdbcTemplate is used.

## Social profile API

See `PROFILE-API.md` for the profile CRUD, public profile discovery, privacy, avatar/cover URL and admin endpoints. Public profile DTOs deliberately omit contact information. Avatar and cover endpoints accept URLs; upload image bytes to object storage separately.
