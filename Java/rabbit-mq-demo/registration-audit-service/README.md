# Registration audit consumer

Spring Boot **4.2.1** / Java 21 consumer for the registration demo's headers-exchange and fanout flows. It runs independently from the publisher and other consumers and owns separate audit queues, bindings, retry policies, and dead-letter queues.

## Message route

```text
POST /api/registrations/headers
  -> user.events.headers (durable HeadersExchange)
  -> eventType=user.registered
     schemaVersion=1
  -> user.registration.headers.audit
  -> RegistrationAuditListener
```

The headers exchange ignores the routing key. Its queue binding uses `x-match=all`, so RabbitMQ delivers a message only when **both** `eventType=user.registered` and `schemaVersion=1` match. The listener logs the event ID. The JSON type alias `user.registered.v1` is used for deserialization and is separate from the routing headers.

The service has its own `UserRegisteredEvent` record; it does not depend on the publisher's Java classes. Keep the event JSON fields and type alias compatible when changing the publisher contract.

## Fanout audit route

The service also binds a separate durable queue, `user.registration.fanout.audit`, to the `user.registration.fanout` fanout exchange. `POST /api/registrations/fanout` sends a copy to this queue along with the email and SMS queues. `FanoutRegistrationAuditListener` logs the event ID. This queue has its own DLX/DLQ (`user.registration.fanout.audit.dlx` / `user.registration.fanout.audit.dlq`); it is deliberately separate from the header-routed audit queue.

## Run locally

Requires Java 21+ and RabbitMQ. Start RabbitMQ and the publisher's local dependencies first:

```bash
cd spring-rabbitmq-registration-mail
docker compose up -d
```

Start the consumer:

```bash
cd registration-audit-service
./mvnw spring-boot:run
```

With the publisher running, send an event:

```bash
curl -i http://localhost:8080/api/registrations/headers \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ravi Kumar","email":"ravi@example.com"}'
```

The publisher responds with HTTP `202 Accepted`; this service logs the consumed event asynchronously.

## Configuration

| Variable | Local default |
|---|---|
| `RABBITMQ_HOST` | `localhost` |
| `RABBITMQ_PORT` | `5672` |
| `RABBITMQ_USERNAME` | `guest` |
| `RABBITMQ_PASSWORD` | `guest` |
| `AUDIT_CONSUMER_CONCURRENCY` | `1` |
| `AUDIT_CONSUMER_MAX_CONCURRENCY` | `4` |
| `AUDIT_CONSUMER_PREFETCH` | `1` |

Multiple service instances can consume the same `user.registration.headers.audit` queue as competing consumers. Do not create a separate queue for each replica.

## Retry and dead letters

Listener failures are retried up to three total attempts. A message that still fails is dead-lettered to `user.events.headers.dlx` and stored in `user.registration.headers.audit.dlq` rather than being requeued indefinitely. Inspect the DLQ in RabbitMQ Management at **http://localhost:15672** (`guest` / `guest`).

## Test

```bash
./mvnw clean test
```
