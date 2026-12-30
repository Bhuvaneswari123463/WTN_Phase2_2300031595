# Exercise 12: Event-Driven Microservices using Apache Kafka

## Objective
Implement asynchronous event-driven communication between `student-service` (Producer) and `marks-service` (Consumer) using Apache Kafka.

## Problem Statement
Set up Kafka broker and `student-events` topic, publish a student registration event from `student-service`, and consume/display it in `marks-service`.

## Implementation Approach
- `RegistrationEvents.java` in `student-service` publishes registration events to `student-events`.
- `RegistrationConsumer.java` in `marks-service` listens with `@KafkaListener(topics = "student-events")` and exposes `/marks/notifications`.
- `compose.yaml` provides a ready-to-run Kafka broker configuration.

## Steps to Execute
```powershell
mvn test
# Optional live Kafka broker:
docker compose up -d kafka
```

## Sample Input
- Student registration event JSON on `student-events` topic.

## Verified Output
- `mvn test`: `RegistrationConsumerTest` passed (`Tests run: 1, Failures: 0, Errors: 0`), verifying event parsing and idempotent notification handling.
