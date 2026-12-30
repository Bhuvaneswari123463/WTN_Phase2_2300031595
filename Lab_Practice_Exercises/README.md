# WTN Phase 2 — Lab Practice Exercises Index

Complete day-wise / topic-wise index of all **32 Hands-On Lab Practice Exercises** from the Wipro TalentNext Phase 2 curriculum (Backend, React JS, TypeScript, and Angular).

> **Note:** Capstone Project exercises are intentionally excluded as requested.

## Complete Exercise Index

| Exercise | Title | Description | Source Location | Compile / Build Command | Execution / Test Command | Status |
|---|---|---|---|---|---|---|
| Exercise_01 | Spring REST API Fundamentals | Student REST CRUD endpoints (`GET`, `POST`, `PUT`, `DELETE`) | `Exercise_01/` | `mvn compile` | `mvn test` / `mvn spring-boot:run` | Verified |
| Exercise_02 | Spring Data JPA and Database Connectivity | `Student` Entity, `JpaRepository`, H2/MySQL, custom finders | `Exercise_02/` | `mvn compile` | `mvn test` | Verified |
| Exercise_03 | Spring Data JPA Advanced Operations | Pagination, sorting, 1:1, 1:N, M:N relationships, custom JPQL | `Exercise_03/` | `mvn compile` | `mvn test` | Verified |
| Exercise_04 | Exception Handling and REST API Validation | Custom exceptions, `@ControllerAdvice`, `@Valid` annotations | `Exercise_04/` | `mvn compile` | `mvn test` | Verified |
| Exercise_05 | Spring Testing and Mocking | JUnit 5, Mockito (`@Mock`, `@InjectMocks`), `MockMvc` | `Exercise_05/` | `mvn compile` | `mvn test` | Verified |
| Exercise_06 | API Documentation using OpenAPI | Springdoc OpenAPI, Swagger UI, `@Operation`, `@Schema` | `Exercise_06/` | `mvn compile` | `mvn test` | Verified |
| Exercise_07 | Introduction to Microservices | 4-module monolith + architecture diagram & comparison | `Exercise_07/` | `mvn compile` | `mvn test` | Verified |
| Exercise_08 | Convert Monolith into Microservices | `student-service` (8081), `course-service` (8082), `marks-service` (8083) | `Exercise_08/` | `mvn compile` | `mvn test` | Verified |
| Exercise_09 | Netflix OSS and Spring Cloud | Eureka Server (8761), service registration, OpenFeign + LoadBalancer | `Exercise_09/` | `mvn compile` | `mvn test` | Verified |
| Exercise_10 | Spring Cloud Gateway | API Gateway routing `/api/students/**`, `/api/courses/**`, `/api/marks/**` | `Exercise_10/` | `mvn compile` | `mvn test` | Verified |
| Exercise_11 | Circuit Breaker using Resilience4J | `@CircuitBreaker`, fallback, `CLOSED`/`OPEN`/`HALF_OPEN` states | `Exercise_11/` | `mvn compile` | `mvn test` | Verified |
| Exercise_12 | Event-Driven Microservices using Apache Kafka | Kafka `student-events` Producer (`student-service`) & Consumer (`marks-service`) | `Exercise_12/` | `mvn compile` | `mvn test` | Verified |
| Exercise_13 | GenAI and Backend Evaluation | GenAI test generation, exception debugging, SQL queries, code review, Postman | `Exercise_13/` | N/A (Docs & SQL) | Review `genai-evaluation.md` & `sql/queries.sql` | Verified |
| Exercise_14 | Introduction to React and Project Setup | Vite React setup + `Welcome` component | `Exercise_14/` | `npm run build` | `npm run dev` | Verified |
| Exercise_15 | React Components and JSX | `Header`, `Footer`, `StudentList`, `StudentDetails`, 5 `StudentCard`s | `Exercise_15/` | `npm run build` | `npm run dev` | Verified |
| Exercise_16 | React Props and State | `StudentCard` props, Counter, Marks Calculator, Student Search | `Exercise_16/` | `npm run build` | `npm test` | Verified |
| Exercise_17 | React Events, Refs and Lifecycle | `onClick`/`onChange`/`onSubmit`, `useRef`, Class Lifecycle vs `useEffect` | `Exercise_17/` | `npm run build` | `npm run dev` | Verified |
| Exercise_18 | Composable Components and Form Handling | Controlled/uncontrolled forms, validation, submitted details | `Exercise_18/` | `npm run build` | `npm test` | Verified |
| Exercise_19 | Higher Order Components and Render Props | `withLogger` HOC, Render Props `DataProvider`, comparison table | `Exercise_19/` | `npm run build` | `npm run dev` | Verified |
| Exercise_20 | Context API and React Router | Multi-page routing, `AuthContext`, protected dashboard route | `Exercise_20/` | `npm run build` | `npm run dev` | Verified |
| Exercise_21 | Routing Transitions and NodeJS | Nested/dynamic React routing + Node HTTP/JSON server, Buffers & Streams | `Exercise_21/` | `npm run build` | `npm test` (in `nodejs-labs/`) | Verified |
| Exercise_22 | ReactJS Evaluation and Backend Integration | React CRUD app integrated with Spring Boot REST APIs via `fetch` | `Exercise_22/` | `npm run build` | `npm test` | Verified |
| Exercise_23 | TypeScript Fundamentals | Types, arrays, functions, loops, conditions, classes, inheritance, interfaces | `Exercise_23/` | `npx tsc` | `npm test` | Verified |
| Exercise_24 | Angular Overview and Angular CLI | Angular CLI structure + `Header`, `Footer`, `Home`, `Student` components | `Exercise_24/` | `npm run build` | `npm start` | Verified |
| Exercise_25 | Angular Components and Data Binding | Interpolation, property, event, and two-way `ngModel` binding | `Exercise_25/` | `npm run build` | `npm start` | Verified |
| Exercise_26 | Angular Directives and Pipes | `@if`/`@for`/`@switch`, `*ngIf`/`*ngFor`, `ngClass`/`ngStyle`, built-in pipes | `Exercise_26/` | `npm run build` | `npm start` | Verified |
| Exercise_27 | Nested Components and Component Communication | `ParentComponent`, `StudentCardComponent`, `@Input`, `@Output`, `EventEmitter` | `Exercise_27/` | `npm run build` | `npm start` | Verified |
| Exercise_28 | Angular Lifecycle Methods | All 8 Angular lifecycle hooks with `console.log()` & UI trace | `Exercise_28/` | `npm run build` | `npm start` | Verified |
| Exercise_29 | Angular Services and Dependency Injection | `StudentService` CRUD methods injected into `StudentComponent` | `Exercise_29/` | `npm run build` | `npm start` | Verified |
| Exercise_30 | Angular Routing and REST API Integration | Routes (`/home`, `/students`, `/students/:id`, `/add-student`), `HttpClient` | `Exercise_30/` | `npm run build` | `npm start` | Verified |
| Exercise_31 | Angular Forms | Template-Driven & Reactive Forms with validators & API submission | `Exercise_31/` | `npm run build` | `npm start` | Verified |
| Exercise_32 | Angular Material and Angular Evaluation | Angular Material Dashboard (`MatTable`, `MatPaginator`, `MatSort`, `MatDialog`, CRUD) | `Exercise_32/` | `npm run build` | `npm start` | Verified |

See [TEST_REPORT.md](TEST_REPORT.md) for detailed compilation, execution, and test case results.
