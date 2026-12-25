# Registration publisher — Spring Boot + RabbitMQ

Spring Boot **4.2.1** / Java 21 publisher application. It validates a registration request, creates a `UserRegisteredEvent`, and publishes it to the shared `user.events` topic exchange. Welcome emails are handled by the separate [`email-consumer-service`](../email-consumer-service/README.md).

## Architecture

```text
Registration API
  POST /api/registrations
          |
          v
RegistrationController -> RegistrationPublisher
          |
          | JSON event, routing key: user.registered
          v
RabbitMQ topic exchange: user.events
          |
          +--> user.registration.email queue --> email-consumer-service replicas
          +--> other subscriber queues (for example analytics)
```

The publisher does not own the email queue or know which email-service instance handles an event. The email service owns its queue, binding, retry policy, and dead-letter queue. Both applications declare the same durable `user.events` topic exchange for this local demo; production teams can manage the shared exchange centrally with infrastructure as code.

## Run the two services locally

Requires Java 21+ and Docker Compose. Use separate terminals.

**Terminal 1 — shared broker and local SMTP inbox:**

```bash
cd spring-rabbitmq-registration-mail
docker compose up -d
```

**Terminal 2 — start the consumer first**, so its queue and binding exist before publishing:

```bash
cd email-consumer-service
./mvnw spring-boot:run
```

**Terminal 3 — start the registration publisher:**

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

The publisher app validates `name` and `email`, then publishes an event with `eventId`, `name`, `email`, and `registeredAt`. Both services map the event type using the stable alias `user.registered.v1`, so the consumer can use its own Java record instead of importing the publisher's Java class.

## RabbitMQ pattern

`user.events` is a topic exchange and `user.registered` is the event routing key. Each independent subscriber needs its own queue and binding. For example, email and analytics each receive a copy in separate queues. Multiple email-service replicas consume the **same** `user.registration.email` queue as competing consumers; they share work rather than each receiving a copy.

The consumer's durable email queue, binding, DLX, and DLQ are defined in the consumer project. The publisher only declares the shared exchange and sends an event.

## Reliability notes

- The publisher marks messages persistent and enables correlated publisher confirms / returns, but this demo does not wait for or inspect those results. For production, handle nacks and unroutable returns; use an outbox if registration data is also persisted.
- The sample does not store users in a database. The UUID in the response is an event/registration reference.
- RabbitMQ may redeliver after consumer failure. SMTP may have accepted an email before the consumer crashes and acknowledges, so duplicate email is possible. Use idempotency for important workflows.
- Use TLS, proper broker credentials, and secret management outside local development.

## Test

```bash
./mvnw test
```
