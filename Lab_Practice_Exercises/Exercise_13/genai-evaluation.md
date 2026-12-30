# GenAI and evaluation lab
## Generated test cases
1. POST valid student -> 201 and matching ID. GET same ID -> 200.
2. POST duplicate ID/email -> 409; blank name/invalid email/marks 101 -> 400.
3. GET nonexistent ID -> 404; PUT valid fields -> 200; DELETE -> 204; later GET -> 404.
4. GET /students/page?page=0&size=5&sort=marks&direction=desc -> ordered page.
5. GET /students/achievers?department=CSE&minimum=80 -> filtered by JPQL.
6. Gateway GET without token -> 401; student writes -> 403; admin writes -> 201.
7. Stop course service and call /students/courses repeatedly -> fallback, OPEN then HALF_OPEN.
8. With Kafka enabled and broker running, register a student -> Marks /marks/notifications contains event notice.
## Debug a Spring Boot exception
DataIntegrityViolationException typically means a relational constraint conflict. Inspect the constraint reported by SQL, validate input, check duplicate IDs/email, verify database/schema, and reproduce with the REST tests. MethodArgumentNotValidException means request validation failed: inspect field errors and correct the request. Use log/stack trace, rather than hiding failures.
## Service review
Validation and repository encapsulation are present. For production: use DB-generated IDs rather than max+1, add a distinct DTO to avoid mass assignment, handle concurrent writes and retries, enforce uniqueness at DB level, add pagination to default listing, separate transactional Kafka outbox, secure downstream services, and avoid exception or PII leaks. Gateway's classroom demo credentials must be replaced with real identity management.
## SQL exercises
See database/queries.sql for a grouped aggregate, ordered filter, pagination, and join. The same sorting/filtering is exercised with repository and HTTP tests. MySQL-specific execution needs the local database profile.
