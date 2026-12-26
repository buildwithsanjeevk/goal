# Registration publisher — Spring Boot + RabbitMQ

Spring Boot **4.2.1** / Java 21 publisher application. It validates registrations and publishes `UserRegisteredEvent` messages using either a topic exchange or a headers exchange. The separate [`email-consumer-service`](../email-consumer-service/README.md) handles topic-routed welcome emails; [`registration-audit-service`](../registration-audit-service/README.md) consumes header-routed events.

## Architecture

```text
POST /api/registrations
  -> user.events (topic exchange)
  -> routing key: user.registered
  -> user.registration.email queue -> email-consumer-service

POST /api/registrations/headers
  -> user.events.headers (headers exchange)
  -> eventType=user.registered, schemaVersion=1
  -> user.registration.headers.audit queue -> registration-audit-service
```

The publisher does not own consumer queues. Each consumer service owns its queue, binding, retry policy, and dead-letter queue. The publisher declares both shared exchanges; their consumer services declare the same exchange types/settings.

## Run locally

Requires Java 21+ and Docker Compose. Use separate terminals.

**Terminal 1 — shared broker and local SMTP inbox:**

```bash
cd spring-rabbitmq-registration-mail
docker compose up -d
```

**Terminal 2 — start the email consumer first:**

```bash
cd email-consumer-service
./mvnw spring-boot:run
```

**Terminal 3 — start the header/audit consumer:**

```bash
cd registration-audit-service
./mvnw spring-boot:run
```

**Terminal 4 — start the registration publisher:**

```bash
cd spring-rabbitmq-registration-mail
./mvnw spring-boot:run
```

Register a user:

```bash
curl -i http://localhost:8080/api/registrations \
  -H 'Content-Type: application/json' \
  -d '{"name":"Asha Sharma","email":"asha@example.com"}'
```

Expected response: HTTP `202 Accepted`. The email is asynchronous; view it at **http://localhost:8025**. RabbitMQ management UI: **http://localhost:15672** (`guest` / `guest`).

The publisher app validates `name` and `email`, then publishes an event with `eventId`, `name`, `email`, and `registeredAt`. All three apps map the event type using the stable alias `user.registered.v1`, so each consumer can use its own Java record instead of importing the publisher's Java class.

To publish to the headers exchange instead:

```bash
curl -i http://localhost:8080/api/registrations/headers \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ravi Kumar","email":"ravi@example.com"}'
```

The audit service logs the received event ID. This endpoint sets AMQP headers `eventType=user.registered` and `schemaVersion=1`; its routing key is empty because a headers exchange ignores routing keys.

## RabbitMQ pattern

`user.events` is a topic exchange and `user.registered` is the event routing key. Each independent subscriber needs its own queue and binding. For example, email and analytics each receive a copy in separate queues. Multiple email-service replicas consume the **same** `user.registration.email` queue as competing consumers; they share work rather than each receiving a copy.

`user.events.headers` is a headers exchange. The publisher sends `eventType` and `schemaVersion` message headers. `registration-audit-service` binds its queue with `x-match=all`, so both values must match. A headers exchange does not route by routing key.

Each consumer owns its durable queue, binding, DLX, and DLQ. The publisher declares exchanges and sends events; it does not declare consumer queues.

## Reliability notes

- The publisher marks messages persistent and enables correlated publisher confirms / returns, but this demo does not wait for or inspect those results. For production, handle nacks and unroutable returns; use an outbox if registration data is also persisted.
- The sample does not store users in a database. The UUID in the response is an event/registration reference.
- RabbitMQ may redeliver after consumer failure. SMTP may have accepted an email before the consumer crashes and acknowledges, so duplicate email is possible. Use idempotency for important workflows.
- Use TLS, proper broker credentials, and secret management outside local development.

## Test

```bash
./mvnw test
```
