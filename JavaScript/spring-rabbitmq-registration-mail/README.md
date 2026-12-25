# Registration email with Spring Boot and RabbitMQ

Spring Boot **4.2.1** / Java 21 demo: registration is accepted over HTTP, a `UserRegisteredEvent` is published to RabbitMQ, and a separate listener sends the welcome email through SMTP. The local SMTP server is Mailpit, so no real email is sent.

## Flow

```text
HTTP POST /api/registrations
          |
          v
RegistrationController -> RegistrationPublisher
          |                 JSON + persistent message
          |                         |
          |                         v
          |                 Topic exchange: user.events
          |                   routing key: user.registered
          |                         |
          |                         v
          |                 durable email queue
          |                         |
          |                  @RabbitListener
          |                         |
          |                         v
          |                 SMTP -> Mailpit inbox
          |
          +-- returns HTTP 202 without waiting for SMTP

Repeated listener failures -> retry (3 total attempts) -> DLX -> dead-letter queue
```

The HTTP request does not wait for the email provider. If SMTP is slow, registration handling remains separate; the broker holds the message until a consumer can process it.

## Run locally

Requires Java 21+ and Docker with Compose.

```bash
docker compose up -d
./mvnw spring-boot:run
```

Register a user:

```bash
curl -i http://localhost:8080/api/registrations \
  -H 'Content-Type: application/json' \
  -d '{"name":"Asha Sharma","email":"asha@example.com"}'
```

Expected response: HTTP `202 Accepted`, a registration ID, and an asynchronous-processing status. Open **http://localhost:8025** to view the captured welcome email. RabbitMQ's local management UI is **http://localhost:15672** (`guest` / `guest`).

Try validation too: omit `name` or send an invalid `email`; Spring returns a 400 response and no event should be sent.

```bash
./mvnw test
```

## RabbitMQ patterns in simple words

| Pattern | Exchange / routing | What it does | Example |
|---|---|---|---|
| Work queue / competing consumers | One queue, multiple consumers | Each message goes to one available consumer; replicas share the work | Many welcome-email workers |
| Publish/subscribe | Fanout exchange, separate queue per subscriber | Each subscriber gets its own copy | Email, analytics, and audit all react to registration |
| Routing | Direct exchange, exact routing key | Send to queues whose binding key exactly matches | `payment.paid` vs `payment.failed` |
| Topic | Topic exchange, pattern routing keys | Route by dot-separated words and wildcards | `user.*` matches one word; `user.#` matches zero or more |
| Headers | Headers exchange | Route using message headers instead of routing-key text | Route by `format=pdf` |
| RPC | Request queue + reply queue/correlation ID | Request and response over messaging | Possible, but usually use HTTP/gRPC unless async RPC is needed |

### Which pattern does this app use?

`user.events` is a **topic exchange**. The registration publisher sends the key `user.registered`; `user.registration.email` is bound with that key. The queue is a work queue: if the app runs with several instances, one instance handles each delivery. To add another independent subscriber (for example analytics), create a *separate queue* bound to the exchange; do not attach analytics as a competing consumer to the email queue.

## Important RabbitMQ terms

- **Producer:** the part that publishes an event (`RegistrationPublisher`).
- **Exchange:** receives messages and routes them (`user.events`).
- **Routing key:** routing label (`user.registered`).
- **Binding:** rule connecting an exchange to a queue.
- **Queue:** durable waiting area for messages (`user.registration.email`).
- **Consumer:** code that receives and handles a message (`WelcomeEmailListener`).
- **Acknowledgement:** listener container acknowledges after successful processing. On an exception, configured retries run; after they are exhausted the message is rejected without requeue and its dead-letter settings route it to the DLQ.
- **DLQ / DLX:** dead-letter queue / exchange. Inspect `user.registration.email.dlq` in the RabbitMQ UI when the listener keeps failing.

The exchange and queues are durable, and the publisher marks each message persistent. These settings help messages survive broker restarts, but they are not a complete delivery guarantee on their own: production systems should also monitor publisher confirms/returns and broker health.

## Concepts this example demonstrates

1. **Decoupling:** the registration HTTP handler publishes an event; it does not know how email is sent.
2. **Asynchronous work:** API responds `202 Accepted` while a consumer processes the email separately.
3. **Topic routing:** event type is represented by a routing key, so new subscribers can be added without changing the publisher.
4. **Competing consumers:** run multiple app replicas to process one email queue with more throughput.
5. **Retry and dead lettering:** transient SMTP failures retry; a repeatedly failing message is kept for investigation instead of looping forever.
6. **JSON message conversion:** the event is exchanged as JSON, not Java object serialization.

## Reliability notes before production

This teaching sample deliberately keeps the registration endpoint small: it publishes the registration event and returns an ID; it does **not** persist users to a database. When adding a database, don't assume a database transaction and a RabbitMQ publish are automatically one atomic operation. A crash between those writes can leave a user row without an email event, or an event for a rolled-back user. Use the **transactional outbox pattern**: save the user and an outbox event in one DB transaction, then a publisher relays outbox rows to RabbitMQ.

RabbitMQ can redeliver after a consumer failure. SMTP may have accepted an email immediately before a crash prevented the consumer acknowledgement, so duplicate email is possible. For important workflows, make handlers idempotent using the event ID plus durable processed-event state; consider provider idempotency support. Configure publisher confirms, alert on unroutable messages/DLQ growth, and use TLS plus credentials/secrets management in deployment.

## Configuration

Local defaults are in `src/main/resources/application.properties`. Override them with environment variables:

| Variable | Local default | Purpose |
|---|---|---|
| `RABBITMQ_HOST` | `localhost` | RabbitMQ host |
| `RABBITMQ_PORT` | `5672` | AMQP port |
| `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD` | `guest` / `guest` | Local-only broker credentials |
| `MAIL_HOST` / `MAIL_PORT` | `localhost` / `1025` | SMTP host and port |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | empty | SMTP credentials |
| `MAIL_FROM` | `no-reply@example.test` | Sender address |
| `MAIL_SMTP_AUTH` | `false` | Enable SMTP authentication if the provider requires it |
| `MAIL_SMTP_STARTTLS` | `false` | Enable STARTTLS if the provider requires it |

For production, set provider-specific TLS/auth properties and keep passwords in a secret manager, not in source control.
