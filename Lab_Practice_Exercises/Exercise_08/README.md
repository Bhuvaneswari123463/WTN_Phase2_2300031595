# Exercise 08: Convert Monolith into Microservices

## Objective
Split the Student Management monolith into three independent Spring Boot microservices with separate controllers, services, and databases.

## Problem Statement
Create `student-service` (port 8081), `course-service` (port 8082), and `marks-service` (port 8083), each with its own REST API, service layer, and database schema (`studentdb`, `coursedb`, `marksdb`).

## Implementation Approach
- Configured three standalone Maven modules with isolated H2/MySQL configurations (`sql/init.sql`).

## Steps to Execute
```powershell
mvn test
# Run each service independently:
java -jar student-service/target/student-service-1.0.0.jar
java -jar course-service/target/course-service-1.0.0.jar
java -jar marks-service/target/marks-service-1.0.0.jar
```

## Sample Input
- `http://localhost:8081/students`, `http://localhost:8082/courses`, `http://localhost:8083/marks`

## Verified Output
- `mvn test`: All 3 microservice modules compiled and passed unit/integration tests.
