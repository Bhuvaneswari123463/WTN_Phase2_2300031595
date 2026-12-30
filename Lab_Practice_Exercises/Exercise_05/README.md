# Exercise 05: Spring Testing and Mocking

## Objective
Write unit tests for `StudentService` using JUnit 5 & Mockito, and integration tests for REST endpoints using `MockMvc`.

## Problem Statement
Test student creation, retrieval, not-found exception, and deletion using `@Mock`, `@InjectMocks`, `when()`, `thenReturn()`, and `verify()`, plus `MockMvc` integration tests.

## Implementation Approach
- `StudentServiceTest` uses `@ExtendWith(MockitoExtension.class)` with mocked `StudentRepository`.
- `StudentControllerIntegrationTest` uses `@SpringBootTest` + `@AutoConfigureMockMvc`.

## Steps to Execute
```powershell
mvn test
```

## Sample Input
- Mocked `Student(1L, "Ananya", "CSE", "ananya@example.com", 91)` and REST JSON payload for `Ravi`.

## Verified Output
- `mvn test`: `Tests run: 5` (4 unit tests + 1 integration test), `Failures: 0, Errors: 0`.
