# Monolithic Architecture & Comparison with Microservices

## 1. Monolithic Architecture Diagram

```mermaid
flowchart TD
    Client["Client (Browser / Postman)"] --> App["Single Spring Boot Monolith (Port 8080)"]
    subgraph Monolith ["Student Management Monolith"]
        StudentMod["Student Module"]
        CourseMod["Course Module"]
        MarksMod["Marks Module"]
        DeptMod["Department Module"]
    end
    App --> Monolith
    StudentMod --> DeptMod
    MarksMod --> StudentMod
    MarksMod --> CourseMod
    Monolith --> DB[("Single Shared Database (H2 / MySQL)")]
```

## 2. Module Dependencies
- **Student Module -> Department Module**: Each student belongs to an academic department (`departmentCode`).
- **Marks Module -> Student Module & Course Module**: Marks records reference both `studentId` and `courseId`.
- **Shared Database Coupling**: All 4 modules share a single `DataSource` and Hibernate `EntityManagerFactory`, meaning schema changes or heavy load in one module affect the entire application.

## 3. Monolithic vs. Microservices Architecture

| Aspect | Monolithic Architecture | Microservices Architecture |
|---|---|---|
| **Deployment Unit** | Single JAR/WAR deployed together | Independent deployable services (`student-service`, `course-service`, `marks-service`) |
| **Database** | Single shared database (`studentdb`) | Database-per-service (`studentdb`, `coursedb`, `marksdb`) |
| **Scaling** | Entire app must be scaled together | Scale individual services independently based on load |
| **Fault Isolation** | A crash in Marks module can bring down Student module | Failures are isolated (protected via Resilience4J Circuit Breaker) |
| **Communication** | In-process Java method calls | REST / OpenFeign / Kafka async events |
| **Complexity** | Simple to develop and test initially | Requires service discovery (Eureka), API Gateway, and distributed tracing |
