# LearnSphere — Project Plan

> Production-style full-stack Learning Management System built with Java 21, Spring Boot 3.5.x, Spring Cloud 2025.0.x, MySQL 8, MinIO, Apache PDFBox, React + TypeScript + Tailwind CSS, and Docker Compose.

---

## 1. Project Objective

LearnSphere enables **Administrators**, **Instructors**, and **Students** to manage the complete online learning lifecycle:

- **Identity & Access:** Registration, login, JWT access tokens, rotating refresh tokens, role-based access control, account approval/suspension, and password change.
- **User Profiles:** Learner/instructor profiles, biographies, headlines, preferences, and admin user directory management.
- **Course Catalog:** Categories, courses, draft/review/published/archived lifecycle, ordered sections and lessons, search, filtering, sorting, and pagination.
- **Learning Materials:** Upload, organize, stream, and download videos, PDFs, slides, and reference files backed by MinIO object storage with strict access checks.
- **Enrollments & Progress:** Idempotent student enrollment, lesson completion tracking, progress percentage calculation, instructor rosters, and student feedback/ratings.
- **Assessments:** Timed/scored quizzes (MCQ single/multi-select, true/false) with auto-grading and assignments with optional MinIO file submissions and instructor grading/rubric feedback.
- **Certificates:** Eligibility verification across lesson progress and required assessments, idempotent PDF generation via Apache PDFBox, MinIO storage, download, and public verification by certificate code.
- **Administration & Analytics:** Instructor approvals, user status governance, course moderation, category management, and real aggregated platform metrics.

---

## 2. Verified Environment Baseline

Inspected on **2026-12-26**:

| Tool / Resource | Detected Version / State | Notes |
|---|---|---|
| OS | Windows 11 (`10.0.26300.0`, amd64) | PowerShell 5.1 shell |
| Hardware | 16 CPU cores, 15.71 GB RAM, 144.29 GB free disk (`C:`) | Sufficient for Docker Compose stack |
| Java / `javac` | Oracle JDK `21.0.8` LTS (`JAVA_HOME=C:\Program Files\Java\jdk-21`) | Target runtime met |
| Apache Maven | `3.9.11` (`MAVEN_HOME=C:\Program Files\Apache Software Foundation\apache-maven-3.9.11`) | Ready |
| Node.js / npm | `v22.17.1` / `10.9.2` | Ready for Vite + React + TS |
| Docker CLI / Compose | `28.3.3` / `v2.39.2-desktop.1` | Installed |
| Docker Daemon | **Not running** (`dockerDesktopLinuxEngine` pipe unavailable) | Must be started before Testcontainers & Compose runs |
| Git | `2.50.1.windows.1` | Ready (repo not yet initialized) |
| Local MySQL CLI | Not installed | MySQL 8 runs via Docker Compose & Testcontainers |

---

## 3. Target Technology Stack (Pinned Versions)

| Layer | Technology | Version |
|---|---|---|
| Language | Java | 21 LTS |
| Framework | Spring Boot | `3.5.9` |
| Cloud Release Train | Spring Cloud (`Northfields`) | `2025.0.1` |
| API Gateway | `spring-cloud-starter-gateway-server-webflux` | Managed by Spring Cloud `2025.0.1` (`4.3.x`) |
| Service Discovery | Netflix Eureka Server/Client | Managed by Spring Cloud `2025.0.1` |
| Inter-Service HTTP | Spring Cloud OpenFeign | Managed by Spring Cloud `2025.0.1` |
| Security / JWT | Spring Security 6 + `io.jsonwebtoken:jjwt-*` | `0.12.7` |
| Persistence / Migrations | Spring Data JPA, Hibernate 6, Flyway (`flyway-core`, `flyway-mysql`) | Managed by Spring Boot `3.5.9` |
| Database | MySQL | `8.0` (isolated database & user per service) |
| Object Storage | MinIO (`io.minio:minio`) | `8.5.17` |
| PDF Generation | Apache PDFBox (`org.apache.pdfbox:pdfbox`) | `3.0.8` |
| API Docs | `springdoc-openapi-starter-webmvc-ui` | `2.8.17` |
| Boilerplate Reduction | Lombok (or Java records for DTOs + explicit mappers) | Managed by Spring Boot `3.5.9` |
| Testing | JUnit 5, Mockito, Spring Boot Test, Testcontainers (`mysql`, `minio`) | Managed by Spring Boot `3.5.9` |
| Build Tool | Apache Maven (multi-module parent POM) | `3.9.11` |
| Frontend | React, TypeScript, Vite, Tailwind CSS, React Router, Axios | React 19 / Vite 6 / Tailwind 4 (pinned during frontend phase) |
| Containerization | Docker + Docker Compose v2 | Multi-stage builds |

---

## 4. Phased Implementation Roadmap

Each phase is implemented, built, tested, verified against acceptance criteria, and documented in `IMPLEMENTATION_STATUS.md` before waiting for the next instruction.

### Phase 0 — Environment Inspection & Architecture Documentation *(Current Phase)*
- Inspect host tooling and workspace state.
- Produce `PROJECT_PLAN.md`, `ARCHITECTURE.md`, `DATABASE_DESIGN.md`, `API_CONTRACTS.md`, `IMPLEMENTATION_STATUS.md`, and `AGENTS.md`.
- **Exit Criteria:** All 6 docs reviewed and consistent across service ports, DB schemas, APIs, DAG dependencies, and acceptance criteria.

### Phase 1 — Repository Skeleton, Common Library, Infrastructure & Env Config
- Initialize parent Maven POM (`pom.xml`), `.gitignore`, `.env.example`, `docker/mysql/init-databases.sql`, `docker/minio/init-buckets.sh`, and baseline `docker-compose.yml` (MySQL 8 + MinIO first, extended as services are built).
- Build `learnsphere-common` (zero business entities/DB): `ApiErrorResponse`, `FieldErrorDetail`, `PageResponse<T>`, common exceptions, `GlobalExceptionHandler` base, `JwtProperties`, `JwtTokenVerifier`, `AuthenticatedUser`, `CorrelationIdFilter`, `InternalServiceKeyFilter`, and `OpenApiConfig` helper.
- Build `discovery-server` (Eureka, port `8761`).
- Build `api-gateway` (Spring Cloud Gateway WebFlux, port `8080`, JWT validation filter, header sanitization, `/internal/**` blocking, CORS, correlation IDs, route definitions, aggregated OpenAPI UI config).
- **Acceptance Criteria:**
  - `mvn clean verify` passes for `learnsphere-common`, `discovery-server`, and `api-gateway`.
  - Unit tests cover JWT validation, error response serialization, header stripping, and `/internal/**` blocking.
  - Docker Compose configuration validates (`docker compose config`).

### Phase 2 — UserService & AuthService (Identity Foundation)
- Implement `user-service` (port `8082`, DB `learnsphere_users`): Flyway `V1`, profile CRUD, instructor directory, admin user listing/filtering/status updates, internal idempotent provisioning endpoint.
- Implement `auth-service` (port `8081`, DB `learnsphere_auth`): Flyway `V1`, BCrypt(12), register (`STUDENT`/`INSTRUCTOR`), login, refresh token rotation with SHA-256 hashing & reuse detection, logout, `/me`, password change, admin bootstrap runner from env vars, admin status update sync, OpenFeign client to `user-service`.
- **Acceptance Criteria:**
  - Unit tests + Testcontainers MySQL integration tests pass for both services.
  - Flyway migrations apply cleanly with `ddl-auto: validate`.
  - No hardcoded secrets; all auth failures return standardized `ApiErrorResponse`.
  - Reuse of a revoked refresh token invalidates the token family.

### Phase 3 — CourseService (Catalog, Curriculum & Lifecycle)
- Implement `course-service` (port `8083`, DB `learnsphere_courses`): Flyway `V1`, categories (with immutable default category seeds only), courses, sections, lessons, status transitions (`DRAFT` -> `PENDING_REVIEW` -> `PUBLISHED` -> `ARCHIVED`), search/filter/sort/pagination, instructor ownership enforcement, admin moderation, OpenFeign client to `user-service`, internal summary & rating-aggregate update endpoints.
- **Acceptance Criteria:**
  - Instructors can only edit/submit their own courses; admins can moderate/publish/archive any course.
  - Published catalog browsing supports keyword search, category, level, minimum rating, sort, and pagination.
  - Unit + Testcontainers integration tests pass.

### Phase 4 — EnrollmentService (Enrollments, Progress & Ratings)
- Implement `enrollment-service` (port `8084`, DB `learnsphere_enrollments`): Flyway `V1`, idempotent enrollment (`UNIQUE(student_id, course_id)`), lesson completion toggling, server-side progress percentage calculation, student "My Courses", instructor course roster & analytics, course feedback/ratings (`UNIQUE(student_id, course_id)`) with instructor reply, one-way aggregate rating sync to `course-service`, internal enrollment verification & progress summary endpoints.
- **Acceptance Criteria:**
  - Duplicate enrollment calls are idempotent and return consistent state.
  - Only enrolled students can mark lessons complete or submit a course rating.
  - Rating create/update/delete recalculates and syncs `average_rating` and `rating_count` to `course-service`.
  - Unit + Testcontainers integration tests pass.

### Phase 5 — ContentService (MinIO Learning Materials & Avatars)
- Implement `content-service` (port `8085`, DB `learnsphere_content`): Flyway `V1`, MinIO SDK integration (`learnsphere-materials`), MIME/extension/size validation, multipart upload, metadata management, streaming/range download & pre-signed/proxied secure access, lesson material ordering, course thumbnail uploads, user avatar uploads, enrollment/ownership authorization via OpenFeign (`course-service`, `enrollment-service`).
- **Acceptance Criteria:**
  - Unauthorized or unenrolled students cannot download non-preview materials.
  - Uploads enforce allowed content types and max sizes; disallowed files return `400`/`415`.
  - Deleting a material removes both MinIO object and DB metadata safely.
  - Unit + Testcontainers (MySQL + MinIO) integration tests pass.

### Phase 6 — AssessmentService (Quizzes, Assignments & Grading)
- Implement `assessment-service` (port `8086`, DB `learnsphere_assessments`): Flyway `V1`, quizzes, questions, options, student quiz attempts with time limit enforcement and server-side auto-grading (never exposing correct answer keys to students before submission), assignments with optional MinIO prompt attachments and student file submissions (`learnsphere-assessments`), instructor grading with score/feedback, internal assessment completion status endpoint for `certificate-service`.
- **Acceptance Criteria:**
  - Students never receive `isCorrect` flags on quiz options prior to grading.
  - Max attempts and time limits are enforced server-side.
  - Only course-owning instructors can create/grade assessments; only enrolled students can submit.
  - Unit + Testcontainers (MySQL + MinIO) integration tests pass.

### Phase 7 — CertificateService (PDFBox Generation & Public Verification)
- Implement `certificate-service` (port `8087`, DB `learnsphere_certificates`): Flyway `V1`, top-level eligibility orchestrator calling `enrollment-service`, `assessment-service`, `course-service`, and `user-service`, idempotent issuance (`UNIQUE(student_id, course_id)`), unique verification code (`LS-YYYY-XXXXXXXX`), branded landscape PDF generation with Apache PDFBox 3.0.8, storage in MinIO (`learnsphere-certificates`), authenticated PDF download, and public verification endpoint (`GET /api/v1/certificates/verify/{code}`).
- **Acceptance Criteria:**
  - Issuance fails with `409 Conflict` / structured eligibility details if required lessons or assessments are incomplete.
  - Repeated issuance requests return the existing certificate idempotently without duplicating DB rows or PDFs.
  - Generated PDF opens cleanly and contains learner name, course title, instructor name, completion date, and verification code (verified by PDFBox text extraction in tests).
  - Unit + Testcontainers (MySQL + MinIO) integration tests pass.

### Phase 8 — React Frontend (`learnsphere-web`)
- Build React + Vite + TypeScript + Tailwind CSS + React Router + Axios application.
- Implement design system tokens, accessible reusable UI components, auth context with in-memory access token + `HttpOnly` refresh cookie handling, role-protected route guards, and error boundary.
- Implement all public, auth, student, instructor, and admin screens wired 100% to live Gateway APIs (zero mock data, zero placeholder buttons).
- Add Vitest / React Testing Library tests for critical flows (auth, route guards, course catalog filters, quiz runner).
- **Acceptance Criteria:**
  - `npm run build` and `npm test` pass with zero TypeScript errors.
  - No console errors, no hardcoded mock arrays, no nonfunctional controls.

### Phase 9 — Full-Stack Docker Compose, End-to-End Verification & Hardening
- Add Dockerfiles for all 9 Java services and `learnsphere-web` (Nginx SPA + `/api` reverse proxy).
- Complete `docker-compose.yml` with healthchecks, startup dependencies, persistent volumes, isolated DB users, and non-root container users.
- Execute full end-to-end verification across registration → admin instructor approval → course creation → material upload → publish → enroll → learn/progress → quiz/assignment → grading → rating → certificate generation & verification.
- Final audit of `.env.example`, security rules, README runbook, OpenAPI aggregation, and `IMPLEMENTATION_STATUS.md`.

---

## 5. Non-Functional Requirements

- **Security:** Stateless JWT (`HS256`, min 256-bit secret via env), BCrypt cost 12, refresh token SHA-256 hashing + rotation + reuse revocation, `X-Internal-Service-Key` for `/internal/**`, Gateway strips spoofed identity headers, CORS allowlist via env, strict file MIME/size validation, parameterized JPA queries only.
- **Reliability:** DB transactions per service (`@Transactional`), optimistic locking (`@Version`), idempotent writes via unique constraints, explicit Feign timeouts, meaningful HTTP status codes.
- **Observability:** Correlation ID (`X-Correlation-Id`) propagated across Gateway, services, Feign calls, and error payloads; Spring Boot Actuator `/actuator/health` & `/actuator/info` (non-sensitive); structured logging without leaking secrets, tokens, or passwords.
- **Maintainability:** Strict layered package structure (`controller`, `service`, `repository`, `entity`, `dto`, `mapper`, `config`, `security`, `exception`, `client`), pure DTO contracts, Flyway migrations, OpenAPI annotations.
- **Zero-Defect Rules:** No mock data in final application, no TODOs/placeholders, no direct cross-DB access, no circular service dependencies, no fabricated test claims.


---

## 6. Phase 5 Completion Note (2026-12-29)
- **Phase 5 (`content-service` lessons, MinIO learning materials, HTTP 206 video streaming, zero-cycle publication readiness & progress wiring, Instructor curriculum builder, Student `/learn/:courseId` workspace, and live *Java Programming Fundamentals* publication & enrollment) is complete and live verified.**
- Phase 6 (`assessment-service`) and Phase 7 (`certificate-service`) remain pending and have not been started.


---

## 7. Phase 6 Completion Note (2026-12-29)
- **Phase 6A (Assignments & Grading), Phase 6B (Online Quizzes & Auto-Evaluation), and Phase 6C (Final Progress Tracking & Course Completion) are complete and live verified.**
- Phase 7 (`certificate-service`) remains pending and has not been started.


---

## 8. Phase 7 Completion Note (2026-12-29)
- **All Phases 0–7 are implemented and live verified** on native Windows without Docker.


---

## 9. Phase 8A Completion Note (2026-12-29)
- **Phase 8A (Professional UI/UX Enhancement, Design System, Public Homepage, Sidebar Dashboards, Route Code Splitting & Multi-Viewport Playwright Verification) is complete and live verified.**
- Phase 8B (advanced analytics) remains unstarted pending user approval.
