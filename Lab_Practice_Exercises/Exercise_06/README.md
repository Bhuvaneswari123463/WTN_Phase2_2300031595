# Exercise 06: API Documentation using OpenAPI

## Objective
Integrate Springdoc OpenAPI and Swagger UI into the Student Management REST API.

## Problem Statement
Document GET, POST, PUT, DELETE endpoints with API descriptions, request parameters, response codes, and schemas, and verify via Swagger UI.

## Implementation Approach
- Added `springdoc-openapi-starter-webmvc-ui` (2.8.8) in `pom.xml`.
- Annotated `OpenApiApplication` (`@OpenAPIDefinition`), `Student` (`@Schema`), and `StudentController` (`@Tag`, `@Operation`, `@Parameter`, `@ApiResponse`).

## Steps to Execute
```powershell
mvn test
mvn spring-boot:run
# Open http://localhost:8080/swagger-ui.html
```

## Sample Input
- `GET /v3/api-docs` and `GET /swagger-ui/index.html`

## Verified Output
- `mvn test`: `Tests run: 1, Failures: 0, Errors: 0` (`OpenApiTest` verified `/v3/api-docs` and Swagger UI return 200 OK).
