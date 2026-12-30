# Exercise 04: Exception Handling and REST API Validation

## Objective
Implement custom business exceptions, global exception handling with `@ControllerAdvice`, and request body validation with `@Valid`.

## Problem Statement
Create `StudentNotFoundException`, `DuplicateStudentException`, `InvalidMarksException`, handle them globally via `@ControllerAdvice` and `@ExceptionHandler`, and validate non-empty name, valid email, and marks between 0 and 100.

## Implementation Approach
- Annotated `Student` with `@NotBlank`, `@Email`, `@Min(0)`, `@Max(100)`.
- Implemented `GlobalExceptionHandler` returning structured JSON error responses for 400, 404, and 409 status codes.

## Steps to Execute
```powershell
mvn test
```

## Sample Input
- Invalid payload (`studentName: ""`, `email: "not-an-email"`, `marks: 120`) -> HTTP 400 Bad Request with `fieldErrors`.

## Verified Output
- `mvn test`: `Tests run: 1, Failures: 0, Errors: 0` (`ValidationAndExceptionTest` passed).
