# Exercise 11: Circuit Breaker using Resilience4J

## Objective
Protect inter-service communication with Resilience4J Circuit Breaker and observe `CLOSED`, `OPEN`, and `HALF_OPEN` states.

## Problem Statement
Integrate Resilience4J into `student-service`, configure failure threshold, wait duration, and fallback method, simulate `course-service` failure, and verify fallback and state transitions.

## Implementation Approach
- Configured `CourseLookup.java` with `@CircuitBreaker(name = "courseService", fallbackMethod = "fallback")` and `CourseLookupController.java` (`/students/courses`, `/students/circuit-state`).
- Verified `CLOSED` -> `OPEN` (with fallback) -> `HALF_OPEN` -> `CLOSED` in `CourseLookupTest.java`.

## Steps to Execute
```powershell
mvn test
```

## Sample Input
- `GET /students/courses` when `course-service` is down -> returns fallback response and transitions circuit to `OPEN`.

## Verified Output
- `mvn test`: `CourseLookupTest` passed (`Tests run: 1, Failures: 0, Errors: 0`).
