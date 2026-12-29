# RabbitMQ Event Routing Demo

A Java 21 / Spring Boot 4.2.1 demo that registers users and routes registration events using **four RabbitMQ exchange strategies**:

1. A **topic exchange** sends the regular registration event to the email service.
2. A **headers exchange** sends a header-routed registration event to a separate audit service.
3. A **fanout exchange** broadcasts a registration event to email, SMS, and audit queues.
4. A **direct exchange** routes to one exact destination key: email or SMS.

The publisher and consumers are independent Spring Boot applications. RabbitMQ is the broker between them; Mailpit captures local email so no real email is sent. The SMS consumer simulates delivery in its logs; no SMS provider is configured.

## Applications

| Application | Responsibility |
|---|---|
| `spring-rabbitmq-registration-mail` | REST API, validation, event creation, publishing |
| `email-consumer-service` | Owns the email queue and sends welcome emails from topic-, fanout-, and direct-routed events |
| `registration-audit-service` | Owns separate queues for header-routed and fanout-routed audit events |
| `sms-consumer-service` | Owns the SMS queue and simulates delivery for fanout- and direct-routed events |

## Architecture

```text
                                      RabbitMQ
                               ┌────────────────────┐
                               │                    │
POST /api/registrations        │ Topic exchange     │
       │                       │ user.events        │
       v                       └─────────┬──────────┘
Registration publisher ── user.registered ──> Email queue
                                                     │
                                           email-consumer-service
                                                     │
                                                     v
                                                 Mailpit SMTP

POST /api/registrations/headers
       │
       v
Registration publisher ── eventType + schemaVersion ──> Headers exchange
                                                         user.events.headers
                                                               │ x-match=all
                                                               v
                                                 Audit queue
                                                 registration-audit-service

POST /api/registrations/fanout
       │
       v
Registration publisher ──> Fanout exchange: user.registration.fanout
                              ├──> user.registration.email ──> email-consumer-service
                              ├──> user.registration.sms ────> sms-consumer-service
                              └──> user.registration.fanout.audit ──> registration-audit-service

POST /api/registrations/direct
       │ channel=EMAIL or SMS
       v
Registration publisher ──> Direct exchange: user.registration.direct
                              ├─ registration.email ──> user.registration.email
                              └─ registration.sms ────> user.registration.sms
```

The publisher does not call consumers directly. Each endpoint publishes one event to one exchange. A fanout exchange ignores routing keys and sends a copy to every bound queue. A direct exchange matches the routing key exactly and sends the event only to the selected destination queue.

## Project layout

```text
rabbit-mq-demo/
├── README.md
├── spring-rabbitmq-registration-mail/   # Publisher REST API
│   ├── docker-compose.yml               # Local RabbitMQ and Mailpit
│   └── src/main/java/...
├── email-consumer-service/              # Topic exchange consumer + email queue
│   └── src/main/java/...
├── registration-audit-service/          # Headers + fanout audit queues
│   └── src/main/java/...
└── sms-consumer-service/                # Fanout SMS queue + simulated delivery
    └── src/main/java/...
```

## Event contract

Each service has its own Java `UserRegisteredEvent` record. `phoneNumber` is optional for topic/headers and direct EMAIL requests, and required for fanout and direct SMS requests. The JSON shape is:

```json
{
  "eventId": "c1b2c3d4-1234-4567-8901-123456789abc",
  "name": "Asha Sharma",
  "email": "asha@example.com",
  "registeredAt": "2026-12-25T10:30:00Z",
  "phoneNumber": "+14155552671"
}
```

All applications map the JSON type alias `user.registered.v1`; they do not depend on a shared Java class. The headers exchange endpoint additionally sets these AMQP message headers:

| Header | Value | Used for |
|---|---|---|
| `eventType` | `user.registered` | Event category / routing |
| `schemaVersion` | `1` | Contract version |

These are application routing headers. The JSON converter's `__TypeId__` header is separate and is used to deserialize the JSON record.

## Flow 1: Topic exchange → welcome email

`POST /api/registrations` validates `name` and `email`, creates a UUID and timestamp, then publishes to:

- Exchange: `user.events` (`TopicExchange`, durable)
- Routing key: `user.registered`
- Queue: `user.registration.email` (owned by the email consumer)

The email consumer handles the event with `WelcomeEmailListener` and sends it through SMTP. Successful sends are logged by registration ID. This request returns HTTP `202 Accepted` without waiting for the email.

## Flow 2: Headers exchange → audit consumer

`POST /api/registrations/headers` validates the same request and calls `RegistrationPublisher.registerWithHeaders()`. It publishes the event to:

- Exchange: `user.events.headers` (`HeadersExchange`, durable)
- Routing key: empty (headers exchanges do not use routing keys)
- Message headers: `eventType=user.registered`, `schemaVersion=1`
- Queue: `user.registration.headers.audit` (owned by the audit consumer)

The queue binding uses `x-match=all`; **both** headers must match before RabbitMQ routes the message to the audit queue. `RegistrationAuditListener` consumes the event and writes an INFO log containing its event ID.

The header route remains independent from the other exchange strategies.

## Flow 3: Fanout exchange → email, SMS, and audit

`POST /api/registrations/fanout` validates `name`, `email`, and an E.164 `phoneNumber`, then publishes one persistent event to:

- Exchange: `user.registration.fanout` (`FanoutExchange`, durable)
- Routing key: empty and ignored by the exchange
- Queues: `user.registration.email`, `user.registration.sms`, and `user.registration.fanout.audit`

Each queue receives its own copy. The email queue is also bound to the topic exchange, while the fanout audit and SMS queues are dedicated to this path. The SMS listener logs a simulated delivery; replace that stub with a real provider integration when ready.

## Flow 4: Direct exchange → selected notification queue

`POST /api/registrations/direct` accepts a `channel` of `EMAIL` or `SMS` and publishes to the durable `user.registration.direct` direct exchange:

| Channel | Exact routing key | Queue |
|---|---|---|
| `EMAIL` | `registration.email` | `user.registration.email` |
| `SMS` | `registration.sms` | `user.registration.sms` |

The publisher maps the enum to a fixed routing key; callers cannot supply arbitrary routing keys. The SMS channel requires an E.164 `phoneNumber`. Unlike fanout, only the queue bound to the matching key receives this message.

## RabbitMQ topology and ownership

| Resource | Owner | Purpose |
|---|---|---|
| `user.events` topic exchange | Shared event contract / publisher declaration | Routes the normal registration event by routing key |
| `user.events.headers` headers exchange | Shared event contract / publisher and audit declaration | Routes the header-strategy event by message headers |
| `user.registration.fanout` fanout exchange | Shared event contract / all fanout subscribers | Broadcasts registration events to every bound queue |
| `user.registration.direct` direct exchange | Shared event contract / email and SMS consumers | Selects one queue using an exact routing key |
| `user.registration.email` queue, email DLX/DLQ | Email consumer | Receives topic, fanout, and direct EMAIL events |
| `user.registration.headers.audit` queue, header audit DLX/DLQ | Audit consumer | Buffers header-routed events |
| `user.registration.fanout.audit` queue, fanout audit DLX/DLQ | Audit consumer | Buffers fanout-routed audit events |
| `user.registration.sms` queue, SMS DLX/DLQ | SMS consumer | Receives fanout and direct SMS events |

The publisher and relevant consumers declare each shared exchange with identical type and durability settings. RabbitMQ does not allow an existing exchange to be changed from one type to another, so each routing strategy has its own exchange name.

## Run locally

Requires Java 21+ and Docker Compose. Start each application in its own terminal, from the repository root.

### Run the complete stack in Docker

From the repository root, one Dockerfile builds each Spring Boot app into its own image, and Compose starts the publisher, all consumers, RabbitMQ, and Mailpit. The email consumer runs **3 replicas by default**; all replicas compete on the same `user.registration.email` queue.

```bash
docker compose up --build -d
```

The API is at **http://localhost:8080**, Mailpit at **http://localhost:8025**, and RabbitMQ Management at **http://localhost:15672** (`demo` / `demo`). Follow logs with `docker compose logs -f registration-publisher email-consumer registration-audit-consumer sms-consumer`; stop the stack with `docker compose down`.

To raise or lower the email consumer count, for example to run five instances:

```bash
docker compose up --scale email-consumer=5 -d
```

The same container image and queue are used by every replica; RabbitMQ distributes each email message to one available consumer. The email service's `EMAIL_CONSUMER_CONCURRENCY` and `EMAIL_CONSUMER_MAX_CONCURRENCY` settings can control listener concurrency inside each replica.

The demo credentials are for this local Compose network only. If the default host ports are already in use, override them, for example:

```bash
PUBLISHER_HTTP_PORT=8081 RABBITMQ_AMQP_PORT=5674 \
RABBITMQ_MANAGEMENT_PORT=15674 MAILPIT_SMTP_PORT=1026 \
MAILPIT_UI_PORT=8026 docker compose up --build -d
```

### 1. Start RabbitMQ and Mailpit

```bash
cd spring-rabbitmq-registration-mail
docker compose up -d
```

Wait until RabbitMQ is healthy.

### 2. Start all consumers

Start the email consumer:

```bash
cd email-consumer-service
./mvnw spring-boot:run
```

In another terminal, start the audit consumer:

```bash
cd registration-audit-service
./mvnw spring-boot:run
```

In another terminal, start the SMS consumer:

```bash
cd sms-consumer-service
./mvnw spring-boot:run
```

### 3. Start the publisher

```bash
cd spring-rabbitmq-registration-mail
./mvnw spring-boot:run
```

Start consumers before publishing so their queues and bindings already exist.

### 4. Try all publishing strategies

**Topic route — welcome email:**

```bash
curl -i http://localhost:8080/api/registrations \
  -H 'Content-Type: application/json' \
  -d '{"name":"Asha Sharma","email":"asha@example.com"}'
```

Expected: HTTP `202 Accepted`; view the captured email at **http://localhost:8025**.

**Headers route — audit event:**

```bash
curl -i http://localhost:8080/api/registrations/headers \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ravi Kumar","email":"ravi@example.com"}'
```

Expected: HTTP `202 Accepted`; the audit consumer logs `Header-routed registration received` with the event ID. Invalid names/emails return HTTP 400 and are not published.

**Fanout route — welcome email, simulated SMS, and audit:**

```bash
curl -i http://localhost:8080/api/registrations/fanout \
  -H 'Content-Type: application/json' \
  -d '{"name":"Maya Singh","email":"maya@example.com","phoneNumber":"+14155552671"}'
```

Expected: HTTP `202 Accepted`; Mailpit receives one welcome email, the SMS consumer logs a simulated delivery, and the audit consumer logs the event ID. The phone number must use E.164 format.

**Direct route — select exactly one notification queue:**

```bash
curl -i http://localhost:8080/api/registrations/direct \
  -H 'Content-Type: application/json' \
  -d '{"name":"Maya Singh","email":"maya@example.com","channel":"EMAIL"}'
```

For SMS, send `"channel":"SMS"` and include `"phoneNumber":"+14155552671"`. `EMAIL` routes only to the email queue; `SMS` routes only to the SMS queue. An invalid channel or missing/invalid SMS phone number returns HTTP 400.

### Local endpoints

- RabbitMQ Management UI: **http://localhost:15672** (`guest` / `guest`)
- RabbitMQ AMQP: `localhost:5672`
- Mailpit SMTP: `localhost:1025`
- Mailpit inbox UI: **http://localhost:8025**

## Scale consumer instances

Replicas within one consumer service share that service's stable queue; they compete for work. Do not create a new queue per replica.

For example, run another audit consumer in a separate terminal:

```bash
cd registration-audit-service
AUDIT_CONSUMER_CONCURRENCY=1 \
AUDIT_CONSUMER_MAX_CONCURRENCY=1 \
./mvnw spring-boot:run
```

Repeat the same command in another terminal. Both instances consume `user.registration.headers.audit`. Similarly, multiple email-service instances share `user.registration.email`.

The audit service accepts `AUDIT_CONSUMER_CONCURRENCY`, `AUDIT_CONSUMER_MAX_CONCURRENCY`, and `AUDIT_CONSUMER_PREFETCH`. The email and SMS services have equivalent `EMAIL_CONSUMER_*` and `SMS_CONSUMER_*` variables. More consumers do not bypass downstream provider or storage limits.

## Retry and dead-letter behavior

Email and audit consumers retry failed listener operations up to three total attempts. The SMS consumer has one total attempt. After the configured attempts are exhausted, rejected messages are not requeued forever:

- Email: `user.events.dlx` → `user.registration.email.dlq`
- Header audit: `user.events.headers.dlx` → `user.registration.headers.audit.dlq`
- Fanout audit: `user.registration.fanout.audit.dlx` → `user.registration.fanout.audit.dlq`
- SMS: `user.registration.sms.dlx` → `user.registration.sms.dlq`

For the SMS demo, an odd UTC second in the event's `registeredAt` timestamp deliberately fails on its first attempt; an even second logs a simulated delivery. A recovery job runs every two minutes, processes up to 10 messages from the SMS DLQ, and skips only this deliberate failure check during replay. The same behavior applies to direct SMS and fanout SMS messages.

Inspect the matching DLQ in RabbitMQ Management if a message repeatedly fails.

## Configuration

RabbitMQ defaults to local development values. The email service also uses the local Mailpit SMTP sink.

| Variable | Local default | Used by |
|---|---|---|
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | `localhost` / `5672` | All applications |
| `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD` | `guest` / `guest` | All applications; local only |
| `MAIL_HOST` / `MAIL_PORT` | `localhost` / `1025` | Email consumer |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | empty | Email consumer |
| `MAIL_FROM` | `no-reply@example.test` | Email consumer |
| `MAIL_SMTP_AUTH` / `MAIL_SMTP_STARTTLS` | `false` / `false` | Email consumer |
| `SMS_CONSUMER_CONCURRENCY` / `SMS_CONSUMER_MAX_CONCURRENCY` | `1` / `4` | SMS consumer |
| `AWS_S3_BUCKET` / `AWS_REGION` | unset / `us-east-1` | S3 uploads from the registration publisher |
| `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` | unset | Local Compose credentials for S3 uploads |

Set production credentials through a secret manager; do not commit them.
S3 upload responses include a direct URL. Public reads require a bucket policy for `s3:GetObject` on `uploads/*`; only enable this for files intended to be public.

## Tests

Run each app's tests:

```bash
cd spring-rabbitmq-registration-mail
./mvnw clean test

cd ../email-consumer-service
./mvnw clean test

cd ../registration-audit-service
./mvnw clean test

cd ../sms-consumer-service
./mvnw clean test
```

The publisher tests cover topic, headers, fanout, and direct routing; consumer topology tests verify the exact direct keys and fanout bindings.

## Demo limitations and production notes

- HTTP `202 Accepted` means the request was accepted for asynchronous processing, not that a downstream consumer completed its work.
- The sample does not persist users in a database.
- SMS delivery is simulated in the consumer logs; no real SMS provider is configured.
- Publisher confirms/returns are enabled but the publisher does not yet wait for or inspect those results. Production code should handle nacks and unroutable returns; use a transactional outbox when publishing alongside database writes.
- RabbitMQ can redeliver if a consumer fails before acknowledgement. SMTP may accept an email just before a crash, so duplicate email is possible; use idempotency for important workflows.
- The publisher and consumers declare shared exchanges. Keep their exchange type, name, and durability identical; mismatches cause RabbitMQ declaration failures.
- Use TLS, restricted broker users/vhosts, monitoring, and managed secrets outside local development.
