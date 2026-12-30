# Exercise 09: Netflix OSS and Spring Cloud

## Objective
Set up Eureka Service Discovery, register microservices, and implement service-to-service communication using OpenFeign and Spring Cloud LoadBalancer.

## Problem Statement
Create `eureka-server` (port 8761), register `student-service`, `course-service`, and `marks-service`, verify via Eureka dashboard, and call `course-service` from `student-service` via `@FeignClient`.

## Implementation Approach
- Annotated `DiscoveryApplication` with `@EnableEurekaServer`.
- Enabled `@EnableFeignClients` in `student-service` with `CourseClient` targeting `course-service`.

## Steps to Execute
```powershell
mvn test
mvn clean package
java -jar eureka-server/target/eureka-server-1.0.0.jar
java -jar course-service/target/course-service-1.0.0.jar
java -jar marks-service/target/marks-service-1.0.0.jar
java -jar student-service/target/student-service-1.0.0.jar
```

## Sample Input
- Open `http://localhost:8761` to verify registered instances, and call `GET http://localhost:8081/students/courses`.

## Verified Output
- `mvn test`: `BUILD SUCCESS` across `eureka-server`, `student-service`, `course-service`, and `marks-service`.
