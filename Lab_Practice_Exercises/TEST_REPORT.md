# WTN Phase 2 — Lab Practice Exercises Test & Verification Report

**Verified on:** 30 December 2026  
**Environment:** Windows 11, JDK 21.0.8, Apache Maven 3.9.11, Node.js v22.17.1, npm 10.9.2

## Summary
- **Total Exercises Identified:** 32 (Backend 01–13, React 14–22, TypeScript 23, Angular 24–32)
- **Compilation / Build Pass Rate:** 31 / 31 executable projects compiled/built (`Exercise_13` is documentation, SQL, and Postman collection)
- **Automated Test Pass Rate:** 100% of unit, integration, and logic tests passed
- **Unresolved Issues / External Infrastructure Notes:**
  - `Exercise_02` and `Exercise_08` include MySQL 8 configuration (`application-mysql.properties`, `sql/init.sql`), while automated verification ran against H2 in-memory because a local MySQL server is not installed.
  - `Exercise_12` includes Kafka Producer/Consumer and `compose.yaml`; consumer event parsing and idempotency were verified via `RegistrationConsumerTest`, while a live Kafka broker was not started.

---

## Detailed Exercise Results

| Exercise | Program / Module | Compilation / Build | Execution / Test Status | Expected Output | Actual Output | Test Cases Executed | Pass / Fail | Notes |
|---|---|---|---|---|---|---|---|---|
| **Exercise_01** | `exercise-01-spring-rest` | `mvn test` — Compiled (3 main, 1 test) | `BUILD SUCCESS` | CRUD endpoints return 200/201/204/404 | `Tests run: 1, Failures: 0, Errors: 0` | `StudentControllerTest.testCrudEndpoints` (GET, POST, GET/{id}, PUT, DELETE, 404) | **PASS** | MockMvc verified |
| **Exercise_02** | `exercise-02-spring-data-jpa` | `mvn test` — Compiled (4 main, 1 test) | `BUILD SUCCESS` | JPA CRUD & custom finders work | `Tests run: 1, Failures: 0, Errors: 0` | `StudentRepositoryTest.testCrudAndCustomFinders` | **PASS** | H2 verified; MySQL profile provided |
| **Exercise_03** | `exercise-03-jpa-advanced` | `mvn test` — Compiled (9 main, 1 test) | `BUILD SUCCESS` | Pagination, sorting, 1:1/1:N/M:N, JPQL | `Tests run: 1, Failures: 0, Errors: 0` | `JpaAdvancedTest.testPaginationSortingRelationshipsAndJpql` | **PASS** | Hibernate DDL & JPQL verified |
| **Exercise_04** | `exercise-04-exception-validation` | `mvn test` — Compiled (7 main, 1 test) | `BUILD SUCCESS` | 404, 400 validation, 409 duplicate | `Tests run: 1, Failures: 0, Errors: 0` | `ValidationAndExceptionTest.testNotFoundValidationAndDuplicate` | **PASS** | `@ControllerAdvice` + `@Valid` verified |
| **Exercise_05** | `exercise-05-testing-mocking` | `mvn test` — Compiled (6 main, 2 test) | `BUILD SUCCESS` | Mockito unit + MockMvc integration pass | `Tests run: 5, Failures: 0, Errors: 0` | 4 Mockito unit tests + 1 `MockMvc` integration test | **PASS** | `@Mock`, `@InjectMocks`, `verify()` |
| **Exercise_06** | `exercise-06-openapi-docs` | `mvn test` — Compiled (3 main, 1 test) | `BUILD SUCCESS` | `/v3/api-docs` & Swagger UI return 200 | `Tests run: 1, Failures: 0, Errors: 0` | `OpenApiTest.testOpenApiDocsAndSwaggerUi` | **PASS** | Springdoc OpenAPI 2.8.8 |
| **Exercise_07** | `exercise-07-monolith-intro` | `mvn test` — Compiled (6 main, 1 test) | `BUILD SUCCESS` | All 4 monolith modules respond | `Tests run: 1, Failures: 0, Errors: 0` | `MonolithControllerTest.testAllFourModules` | **PASS** | Plus `architecture.md` |
| **Exercise_08** | `student/course/marks-service` | `mvn test` — Compiled (3 modules) | `BUILD SUCCESS` | 3 independent services compile & test | All 3 modules passed | `CourseLookupTest`, `RegistrationConsumerTest` | **PASS** | Ports 8081, 8082, 8083 |
| **Exercise_09** | `eureka-server` + 3 services | `mvn test` — Compiled (4 modules) | `BUILD SUCCESS` | Eureka + Feign client modules pass | All 4 modules passed | `CourseLookupTest`, `RegistrationConsumerTest` | **PASS** | Eureka 8761 + OpenFeign |
| **Exercise_10** | `api-gateway` | `mvn test` — Compiled | `BUILD SUCCESS` | Gateway compiles with discovery routes | `BUILD SUCCESS` | Maven compile & package | **PASS** | Routes `/api/students/**`, `/api/courses/**`, `/api/marks/**` |
| **Exercise_11** | `student-service` (Resilience4J) | `mvn test` — Compiled | `BUILD SUCCESS` | `CLOSED` -> `OPEN` -> `HALF_OPEN` -> `CLOSED` | `Tests run: 1, Failures: 0, Errors: 0` | `CourseLookupTest` | **PASS** | Fallback verified |
| **Exercise_12** | `student-service` + `marks-service` | `mvn test` — Compiled (2 modules) | `BUILD SUCCESS` | Kafka consumer parses & deduplicates events | `Tests run: 1, Failures: 0, Errors: 0` | `RegistrationConsumerTest` | **PASS** | Live Kafka broker optional via `compose.yaml` |
| **Exercise_13** | GenAI & Backend Evaluation | N/A (Docs, SQL, Postman) | Verified | Complete GenAI review, SQL, Postman | Files verified | Manual inspection | **PASS** | `genai-evaluation.md`, `queries.sql` |
| **Exercise_14** | `exercise-14-react-setup` | `vite build` — Built (30 modules) | `dist/` generated (4.75s) | Production bundle builds | `dist/index.html`, JS & CSS | Vite build | **PASS** | `Welcome` component |
| **Exercise_15** | `exercise-15-react-components-jsx` | `vite build` — Built (33 modules) | `dist/` generated (3.98s) | Production bundle builds | `dist/index.html`, JS | Vite build | **PASS** | 5 student cards composed |
| **Exercise_16** | `exercise-16-react-props-state` | `vite build` — Built (29 modules) | `npm test`: 2/2 passed | Marks calculator & search pass | `ok 1`, `ok 2` (`node --test`) | `logic.test.js` (2 tests) | **PASS** | Props, Counter, Calculator, Search |
| **Exercise_17** | `exercise-17-react-events-refs-lifecycle` | `vite build` — Built (28 modules) | `dist/` generated (15.64s) | Production bundle builds | `dist/index.html`, JS | Vite build | **PASS** | Events, `useRef`, Class vs `useEffect` |
| **Exercise_18** | `exercise-18-react-forms` | `vite build` — Built (29 modules) | `npm test`: 2/2 passed | Form validation catches & accepts data | `ok 1`, `ok 2` (`node --test`) | `validation.test.js` (2 tests) | **PASS** | Controlled & Uncontrolled |
| **Exercise_19** | `exercise-19-hoc-render-props` | `vite build` — Built (29 modules) | `dist/` generated (14.64s) | Production bundle builds | `dist/index.html`, JS | Vite build | **PASS** | `withLogger` HOC & Render Props |
| **Exercise_20** | `exercise-20-context-router` | `vite build` — Built (41 modules) | `dist/` generated (11.69s) | Production bundle builds | `dist/index.html`, JS | Vite build | **PASS** | `AuthContext` & Protected Route |
| **Exercise_21** | `react-routing` + `nodejs-labs` | `vite build` (40 modules) + Node | `npm test`: 1/1 passed + streams | JSON API & Buffers/Streams pass | `ok 1`, `Buffer length: 18`, `Read through stream: 2 students` | `server.test.mjs`, `buffers-streams.mjs` | **PASS** | Nested/dynamic routes + Node HTTP |
| **Exercise_22** | `exercise-22-react-backend-integration` | `vite build` — Built (29 modules) | `npm test`: 1/1 passed | Search & REST integration build | `ok 1` (`node --test`) | `api.test.js` (1 test) | **PASS** | CRUD + offline fallback |
| **Exercise_23** | `exercise-23-typescript-fundamentals` | `tsc` — Compiled | `node dist/basics.js && dist/student.js` | Prints grades, average, PASS/FAIL | `Average Marks: 75.6`, `101..103` printed | TypeScript strict compile & run | **PASS** | Classes, inheritance, interfaces |
| **Exercise_24** | Angular CLI & Components | `ng build` — Built (104.66 kB) | `dist/student-angular` generated | Angular bundle compiles | `Application bundle generation complete` | `ng build` | **PASS** | Header, Footer, Home, Student |
| **Exercise_25** | Angular Data Binding | `ng build` — Built (146.67 kB) | `dist/student-angular` generated | Angular bundle compiles | `Application bundle generation complete` | `ng build` | **PASS** | Interpolation, Property, Event, `ngModel` |
| **Exercise_26** | Angular Directives & Pipes | `ng build` — Built (203.88 kB) | `dist/student-angular` generated | Angular bundle compiles | `Application bundle generation complete` | `ng build` | **PASS** | `@if`/`@for`/`@switch`, `*ngIf`/`*ngFor`, pipes |
| **Exercise_27** | Angular Nested Components | `ng build` — Built (116.34 kB) | `dist/student-angular` generated | Angular bundle compiles | `Application bundle generation complete` | `ng build` | **PASS** | `@Input`, `@Output`, `EventEmitter` |
| **Exercise_28** | Angular Lifecycle Methods | `ng build` — Built (115.77 kB) | `dist/student-angular` generated | Fixed JSX `{' '}` error; built cleanly | `Application bundle generation complete` | `ng build` | **PASS** | All 8 lifecycle hooks |
| **Exercise_29** | Angular Services & DI | `ng build` — Built (156.33 kB) | `dist/student-angular` generated | Angular bundle compiles | `Application bundle generation complete` | `ng build` | **PASS** | `StudentService` CRUD |
| **Exercise_30** | Angular Routing & REST API | `ng build` — Built (270.58 kB) | `dist/student-angular` generated | Angular bundle compiles | `Application bundle generation complete` | `ng build` | **PASS** | `RouterOutlet`, `HttpClient` |
| **Exercise_31** | Angular Forms | `ng build` — Built (190.53 kB) | `dist/student-angular` generated | Angular bundle compiles | `Application bundle generation complete` | `ng build` | **PASS** | Template-Driven & Reactive Forms |
| **Exercise_32** | Angular Material Dashboard | `ng build` — Built (778.48 kB) | `dist/student-angular` generated | Angular bundle compiles | `Application bundle generation complete` | `ng build` | **PASS** | `MatTable`, `MatPaginator`, `MatSort`, `MatDialog` |
