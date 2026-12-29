# Registration publisher — Spring Boot + RabbitMQ

Spring Boot **4.2.1** / Java 21 publisher application. It validates registrations and publishes `UserRegisteredEvent` messages using topic, headers, fanout, or direct exchanges. The [`email-consumer-service`](../email-consumer-service/README.md) handles email events; [`registration-audit-service`](../registration-audit-service/README.md) consumes audit events; [`sms-consumer-service`](../sms-consumer-service/README.md) simulates SMS delivery.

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

POST /api/registrations/fanout
  -> user.registration.fanout (fanout exchange)
  -> user.registration.email queue
  -> user.registration.sms queue
  -> user.registration.fanout.audit queue

POST /api/registrations/direct
  -> user.registration.direct (direct exchange)
  -> channel=EMAIL: registration.email -> user.registration.email
  -> channel=SMS:   registration.sms   -> user.registration.sms
```

The publisher does not own consumer queues. Each consumer service owns its queue, binding, retry policy, and dead-letter queue. The publisher declares all four exchanges; their consumer services declare the same exchange types/settings.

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

**Terminal 4 — start the SMS consumer:**

```bash
cd sms-consumer-service
./mvnw spring-boot:run
```

**Terminal 5 — start the registration publisher:**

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

The publisher validates `name` and `email`, then publishes an event with `eventId`, `name`, `email`, and `registeredAt`. Fanout registration additionally requires `phoneNumber` in E.164 format. All applications map the event type using the stable alias `user.registered.v1`, so each consumer can use its own Java record instead of importing the publisher's Java class.

To publish to the headers exchange instead:

```bash
curl -i http://localhost:8080/api/registrations/headers \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ravi Kumar","email":"ravi@example.com"}'
```

The audit service logs the received event ID. This endpoint sets AMQP headers `eventType=user.registered` and `schemaVersion=1`; its routing key is empty because a headers exchange ignores routing keys.

To broadcast to all fanout subscribers:

```bash
curl -i http://localhost:8080/api/registrations/fanout \
  -H 'Content-Type: application/json' \
  -d '{"name":"Maya Singh","email":"maya@example.com","phoneNumber":"+14155552671"}'
```

The fanout endpoint requires an E.164 phone number. It produces one copy per bound queue: the email consumer sends through Mailpit, the audit consumer logs the event ID, and the SMS consumer logs a simulated delivery (no real SMS is sent).

To route a registration to one destination with a direct exchange:

```bash
curl -i http://localhost:8080/api/registrations/direct \
  -H 'Content-Type: application/json' \
  -d '{"name":"Maya Singh","email":"maya@example.com","channel":"EMAIL"}'
```

Set `"channel":"SMS"` and include `"phoneNumber":"+14155552671"` to route only to the SMS queue. The publisher maps the enum to a fixed routing key (`registration.email` or `registration.sms`); it does not accept a caller-provided routing key.

## Upload a file to S3

The publisher exposes `POST /api/files` as a multipart upload endpoint. Configure `AWS_S3_BUCKET` and `AWS_REGION`; the AWS SDK uses its default credential provider chain (`AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` for local Compose use, or an IAM role in AWS). Credentials are not stored in the repository. Without a bucket configured, the endpoint responds with `503 Service Unavailable`.

For the full Docker Compose stack, export the bucket, region, and local development credentials before starting the publisher:

```bash
export AWS_S3_BUCKET=your-bucket-name
export AWS_REGION=your-bucket-region
export AWS_ACCESS_KEY_ID=your-access-key
export AWS_SECRET_ACCESS_KEY=your-secret-key
docker compose up --build -d registration-publisher
```

Upload a file using the multipart field name `file`:

```bash
curl -i http://localhost:8080/api/files \
  -F 'file=@./example.pdf'
```

The response includes the generated object key and direct S3 URL, along with content type and size. For the URL to be readable by anyone, allow public `s3:GetObject` only for this upload prefix and configure S3 Block Public Access to permit that bucket policy. This makes every object under `uploads/` publicly readable; it does not allow listing the bucket. Uploads are limited to 10 MB by default. Do not upload sensitive files.

For this bucket, the read-only public bucket policy is:

```json
{
  "Version": "2012-10-17",
  "Statement": [{
    "Sid": "PublicReadUploadedFiles",
    "Effect": "Allow",
    "Principal": "*",
    "Action": "s3:GetObject",
    "Resource": "arn:aws:s3:::sanjeevscet3894839/uploads/*"
  }]
}
```

Keep the IAM user's `s3:PutObject` permission separate; the bucket policy above grants public reads only.

## RabbitMQ pattern

`user.events` is a topic exchange and `user.registered` is the event routing key. Each independent subscriber needs its own queue and binding. For example, email and analytics each receive a copy in separate queues. Multiple email-service replicas consume the **same** `user.registration.email` queue as competing consumers; they share work rather than each receiving a copy.

`user.events.headers` is a headers exchange. The publisher sends `eventType` and `schemaVersion` message headers. `registration-audit-service` binds its queue with `x-match=all`, so both values must match. A headers exchange does not route by routing key.

`user.registration.fanout` is a dedicated fanout exchange for the registration broadcast. It ignores routing keys and copies each message to every bound queue: email, SMS, and a separate fanout-audit queue. Fanout subscribers have independent queues; replicas within one subscriber service share that service's queue.

`user.registration.direct` is a direct exchange. It matches `registration.email` or `registration.sms` exactly and delivers to only the corresponding bound queue. Direct EMAIL does not also trigger SMS; use the fanout endpoint when all subscribers should receive a copy.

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
