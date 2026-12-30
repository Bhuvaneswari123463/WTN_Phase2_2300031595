# Exercise 10: Spring Cloud Gateway

## Objective
Create a centralized API Gateway with service-discovery routing for all backend microservices.

## Problem Statement
Route `/api/students/**` -> `student-service`, `/api/courses/**` -> `course-service`, and `/api/marks/**` -> `marks-service` using Spring Cloud Gateway.

## Implementation Approach
- Configured `api-gateway/src/main/resources/application.yml` with Eureka `lb://` routes, `StripPrefix=1`, and JWT security filters.
- Direct service access (ports 8081–8083) bypasses centralized auth and routing, whereas Gateway access (port 8080) enforces unified routing, CORS, and JWT validation.

## Steps to Execute
```powershell
mvn test
mvn package
java -jar api-gateway/target/api-gateway-1.0.0.jar
```

## Sample Input
- `GET http://localhost:8080/api/students` (routed via Gateway to `lb://student-service`)

## Verified Output
- `mvn test`: `api-gateway` compiled and packaged cleanly (`BUILD SUCCESS`).
