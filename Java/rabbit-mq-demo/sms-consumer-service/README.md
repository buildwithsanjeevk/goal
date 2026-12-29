# SMS consumer service

Spring Boot **4.2.1** / Java 21 RabbitMQ consumer for the registration fanout flow. This demo simulates SMS delivery in its logs; it does not call an SMS provider or send real messages.

## Fanout route

```text
POST /api/registrations/fanout
  -> user.registration.fanout (durable FanoutExchange)
  -> user.registration.sms
  -> RegistrationSmsListener
```

The fanout exchange ignores routing keys and copies each message to every bound queue. The SMS service owns the durable `user.registration.sms` queue and its binding, retry policy, and dead-letter queue. It validates that the event has a phone number before logging a simulated delivery. For this demo, an odd UTC second in the event's `registeredAt` timestamp deliberately fails on the original delivery; an even second logs a simulated delivery. A scheduled recovery job replays DLQ messages every two minutes and skips only this deliberate failure check. Phone numbers are required in E.164 format on the publisher endpoint.

The queue is also bound to `user.registration.direct` with the exact routing key `registration.sms`. A direct `EMAIL` request does not reach this queue; `POST /api/registrations/direct` routes here only when `channel` is `SMS`.

The service has its own `UserRegisteredEvent` record and maps the stable JSON type alias `user.registered.v1`; it does not import Java classes from the publisher.

## Run locally

For the full Docker setup, follow the repository-root [Docker instructions](../README.md#run-the-complete-stack-in-docker). To run this service directly, start RabbitMQ, then:

```bash
cd sms-consumer-service
./mvnw spring-boot:run
```

Start the publisher and send a fanout registration:

```bash
curl -i http://localhost:8080/api/registrations/fanout \
  -H 'Content-Type: application/json' \
  -d '{"name":"Maya Singh","email":"maya@example.com","phoneNumber":"+14155552671"}'
```

The email and audit services receive their own copies from their own queues. This service logs a simulated delivery with the event ID; no phone number is written to the log.

## Configuration and scaling

| Variable | Local default |
|---|---|
| `RABBITMQ_HOST` | `localhost` |
| `RABBITMQ_PORT` | `5672` |
| `RABBITMQ_USERNAME` | `guest` |
| `RABBITMQ_PASSWORD` | `guest` |
| `SMS_CONSUMER_CONCURRENCY` | `1` |
| `SMS_CONSUMER_MAX_CONCURRENCY` | `4` |
| `SMS_CONSUMER_PREFETCH` | `1` |

Multiple SMS consumer instances share `user.registration.sms` as competing consumers. Do not create a queue for each replica.

## Retry and dead letters

SMS listener failures have one total attempt (no retries). An event with an odd `registeredAt` second is rejected immediately and sent to `user.registration.sms.dlq` through `user.registration.sms.dlx`. Every two minutes, the recovery job processes up to 10 messages from that DLQ, acknowledges successful replays, and leaves failed replays in the DLQ for the next run. Recovery uses manual acknowledgements so a message is removed only after successful processing.

## Test

```bash
./mvnw clean test
```
