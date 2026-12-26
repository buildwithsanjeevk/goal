# Email consumer service

Independent Spring Boot **4.2.1** / Java 21 application. It owns the welcome-email queue topology and consumes `UserRegisteredEvent` messages from topic and fanout exchanges. It has no HTTP server; run as many instances as needed against the same queue.

## Start the demo

To run all apps as containers, use the repository-root [Docker setup](../README.md#run-the-complete-stack-in-docker). The Compose stack starts three email-consumer replicas by default.

Start RabbitMQ and Mailpit using the Compose file in the publisher project, then run this service before the publisher:

```bash
cd ../spring-rabbitmq-registration-mail
docker compose up -d

cd ../email-consumer-service
./mvnw spring-boot:run
```

In another terminal, start the publisher:

```bash
cd spring-rabbitmq-registration-mail
./mvnw spring-boot:run
```

Send a registration to `http://localhost:8080/api/registrations`; the email appears in Mailpit at **http://localhost:8025**. RabbitMQ queues and bindings can be inspected at **http://localhost:15672** (`guest` / `guest`).

## Ownership and scaling

- `EmailRabbitTopology` declares the shared `user.events` topic exchange and `user.registration.fanout` fanout exchange with the same durable settings as the publisher, plus this service's durable `user.registration.email` queue and bindings to both exchanges.
- It also binds the queue to `user.registration.direct` with the exact key `registration.email`; a direct request targeting SMS does not reach this queue.
- A normal registration arrives from `user.events`; a fanout registration arrives from `user.registration.fanout`. Each publisher endpoint sends to only one exchange, so this queue gets one copy per registration request.
- Fanout events may include `phoneNumber`; the email listener ignores it.
- It also declares the email-specific DLX and DLQ. After three listener attempts, a rejected message is routed to `user.registration.email.dlq`.
- `WelcomeEmailListener` handles one event and sends the email with `JavaMailSender`. A success INFO log includes the event ID, not the recipient's address.
- To add capacity, run additional instances of this same application. All instances consume the same stable queue, so RabbitMQ distributes work among them. Do not name a separate queue for each pod.
- With the root Compose stack, scale horizontally with `docker compose up --scale email-consumer=5 -d` (replace `5` with the desired replica count). Compose starts/stops replicas while keeping them on `user.registration.email`.
- For a local two-instance demo, run `EMAIL_CONSUMER_CONCURRENCY=1 EMAIL_CONSUMER_MAX_CONCURRENCY=1 ./mvnw spring-boot:run` in two terminals. Both connect to `user.registration.email`.
- To add another independent subscriber such as analytics, that service should own a separate queue and binding; it will receive its own copy of matching events.

The publisher and consumer define separate Java records with matching JSON fields. They use the wire type alias `user.registered.v1`, not a shared Java package. Treat this payload as a versioned event contract and evolve it compatibly.

For local tuning, configure listener concurrency and prefetch in `src/main/resources/application.properties`. Keep prefetch appropriate for SMTP latency/provider limits; more threads do not bypass the email provider's rate limits.

## Configuration

RabbitMQ and SMTP defaults point to the local Compose services. Override these with environment variables in another environment:

| Variable | Local default | Purpose |
|---|---|---|
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | `localhost` / `5672` | RabbitMQ connection |
| `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD` | `guest` / `guest` | Local-only credentials |
| `MAIL_HOST` / `MAIL_PORT` | `localhost` / `1025` | SMTP connection |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | empty | SMTP credentials |
| `MAIL_FROM` | `no-reply@example.test` | Sender address |
| `MAIL_SMTP_AUTH` / `MAIL_SMTP_STARTTLS` | `false` / `false` | Provider-specific SMTP options |

```bash
./mvnw test
```
