# Exercise 01: Spring REST API Fundamentals

## Objective
Build a Spring Boot Student Management REST API supporting full CRUD operations.

## Problem Statement
Create a Spring Boot project with a `Student` model (`studentId`, `studentName`, `department`, `email`, `marks`) and a `StudentController` exposing `GET /students`, `GET /students/{id}`, `POST /students`, `PUT /students/{id}`, and `DELETE /students/{id}`.

## Implementation Approach
- Implemented `Student` POJO and `StudentController` using `@RestController`, `@RequestMapping("/students")`, and an in-memory `ConcurrentHashMap`.
- Verified all 5 HTTP endpoints via `StudentControllerTest` (`@WebMvcTest` + `MockMvc`).

## Steps to Execute
```powershell
mvn test
mvn spring-boot:run
```

## Sample Input (`POST /students`)
```json
{
  "studentId": 201,
  "studentName": "Meera",
  "department": "IT",
  "email": "meera@example.com",
  "marks": 95
}
```

## Verified Output
- `mvn test`: `Tests run: 1, Failures: 0, Errors: 0` (HTTP 200, 201, 204, 404 verified).
