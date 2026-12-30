# LearnSphere — System Architecture

---

## 1. High-Level Architecture

LearnSphere uses a **database-per-service microservices architecture** behind a reactive **Spring Cloud Gateway** with **Netflix Eureka** service discovery, synchronous **OpenFeign** REST clients, **MySQL 8** (isolated databases & users), **MinIO** object storage, **Apache PDFBox** PDF rendering, and a **React + TypeScript** SPA.

```mermaid
flowchart TB
    Browser["React + Vite + TS SPA (learnsphere-web)"]
    GW["API Gateway (WebFlux :8080)"]
    EUR["Eureka Discovery Server (:8761)"]

    subgraph Services["Business Microservices"]
        AUTH["AuthService (:8081)"]
        USER["UserService (:8082)"]
        COURSE["CourseService (:8083)"]
        ENROLL["EnrollmentService (:8084)"]
        CONTENT["ContentService (:8085)"]
        ASSESS["AssessmentService (:8086)"]
        CERT["CertificateService (:8087)"]
    end

    subgraph Data["MySQL 8 (Isolated Databases & Users)"]
        DB_A[("learnsphere_auth")]
        DB_U[("learnsphere_users")]
        DB_C[("learnsphere_courses")]
        DB_E[("learnsphere_enrollments")]
        DB_M[("learnsphere_content")]
        DB_AS[("learnsphere_assessments")]
        DB_CR[("learnsphere_certificates")]
    end

    subgraph Storage["MinIO Object Storage (:9000)"]
        B_MAT[("learnsphere-materials")]
        B_ASS[("learnsphere-assessments")]
        B_CRT[("learnsphere-certificates")]
    end

    Browser -->|"/api/v1/** (HTTPS/HTTP + Bearer JWT + HttpOnly Refresh Cookie)"| GW
    GW --> AUTH & USER & COURSE & ENROLL & CONTENT & ASSESS & CERT

    GW -.->|Discovery| EUR
    AUTH & USER & COURSE & ENROLL & CONTENT & ASSESS & CERT -.->|Register & Heartbeat| EUR

    AUTH --- DB_A
    USER --- DB_U
    COURSE --- DB_C
    ENROLL --- DB_E
    CONTENT --- DB_M
    ASSESS --- DB_AS
    CERT --- DB_CR

    CONTENT --- B_MAT
    ASSESS --- B_ASS
    CERT --- B_CRT
```

---

## 2. Repository Structure (Multi-Module Maven + Frontend)

```text
LMS/
├── pom.xml                          # Parent POM (Spring Boot 3.5.9, Spring Cloud 2025.0.1, Java 21)
├── .env.example                     # Documented environment variable template (no real secrets)
├── .gitignore
├── docker-compose.yml               # Full local production-style stack
├── docker/
│   ├── mysql/init-databases.sql     # Creates 7 databases + 7 isolated service users
│   └── minio/init-buckets.sh        # Creates 3 buckets with private default policy
├── learnsphere-common/              # Shared technical library (NO entities, NO DB, NO Feign clients)
├── discovery-server/                # Eureka Server (:8761)
├── api-gateway/                     # Spring Cloud Gateway WebFlux (:8080)
├── auth-service/                    # AuthService (:8081)
├── user-service/                    # UserService (:8082)
├── course-service/                  # CourseService (:8083)
├── enrollment-service/              # EnrollmentService (:8084)
├── content-service/                 # ContentService (:8085)
├── assessment-service/              # AssessmentService (:8086)
├── certificate-service/             # CertificateService (:8087)
├── learnsphere-web/                 # React + Vite + TypeScript + Tailwind CSS frontend
├── PROJECT_PLAN.md
├── ARCHITECTURE.md
├── DATABASE_DESIGN.md
├── API_CONTRACTS.md
├── IMPLEMENTATION_STATUS.md
└── AGENTS.md
```

### Standard Package Layout Inside Each Business Microservice

```text
com.learnsphere.<service>/
├── <Service>Application.java
├── client/          # OpenFeign interfaces + fallback/error decoders (where applicable)
├── config/          # Web/Feign/MinIO/OpenAPI/Async/Properties configuration
├── controller/      # REST controllers (/api/v1/... and /internal/...)
├── dto/
│   ├── request/     # Bean-validated request records/classes
│   └── response/    # Pure API response DTOs (never JPA entities)
├── entity/          # JPA entities + enums + auditing base
├── exception/       # Service-specific domain exceptions + @RestControllerAdvice
├── mapper/          # Explicit stateless Entity <-> DTO mappers
├── repository/      # Spring Data JPA repositories & Specifications
├── security/        # SecurityFilterChain, ownership validators, internal key guard
└── service/         # Interfaces + @Service @Transactional business logic
```

---

## 3. Service Inventory & Boundaries

| Service | Module / Eureka ID | Port | Database | MinIO Bucket | Responsibility |
|---|---|---|---|---|---|
| Eureka Server | `discovery-server` | `8761` | — | — | Service registry & health discovery |
| API Gateway | `api-gateway` | `8080` | — | — | Edge routing, JWT check, header sanitization, CORS, correlation IDs, OpenAPI aggregation |
| AuthService | `auth-service` | `8081` | `learnsphere_auth` | — | Credentials, roles, account status, JWT issuing, refresh token rotation/revocation, password management |
| UserService | `user-service` | `8082` | `learnsphere_users` | — | User profiles, instructor bios/specialties, social links, notification preferences, directory queries |
| CourseService | `course-service` | `8083` | `learnsphere_courses` | — | Categories, courses, sections, lessons, publishing/moderation lifecycle, denormalized rating summary |
| EnrollmentService | `enrollment-service` | `8084` | `learnsphere_enrollments` | — | Enrollments, lesson progress, completion %, instructor rosters, course feedback & ratings |
| ContentService | `content-service` | `8085` | `learnsphere_content` | `learnsphere-materials` | Learning material metadata & binary storage, thumbnails, avatars, streaming/download authorization |
| AssessmentService | `assessment-service` | `8086` | `learnsphere_assessments` | `learnsphere-assessments` | Quizzes, question banks, auto-graded attempts, assignments, file submissions, instructor grading |
| CertificateService | `certificate-service` | `8087` | `learnsphere_certificates` | `learnsphere-certificates` | Eligibility orchestration, idempotent issuance, Apache PDFBox rendering, download, public verification |

---

## 4. Acyclic Inter-Service Dependency Graph (Zero Circular Dependencies)

Every OpenFeign call strictly flows from a **higher architectural layer** to a **lower layer**, guaranteeing a Directed Acyclic Graph (DAG):

```mermaid
flowchart LR
    subgraph L4["Layer 4 (Orchestrator)"]
        CERT["certificate-service"]
    end
    subgraph L3["Layer 3 (Learning Extensions)"]
        CONTENT["content-service"]
        ASSESS["assessment-service"]
    end
    subgraph L2["Layer 2 (Participation & Progress)"]
        ENROLL["enrollment-service"]
    end
    subgraph L1["Layer 1 (Identity & Catalog)"]
        AUTH["auth-service"]
        COURSE["course-service"]
    end
    subgraph L0["Layer 0 (Leaf)"]
        USER["user-service"]
    end

    AUTH -->|"provision / status sync"| USER
    COURSE -->|"validate instructor"| USER
    ENROLL -->|"verify course, lesson count, sync ratings"| COURSE
    ENROLL -->|"student/reviewer snapshot"| USER
    CONTENT -->|"verify course/lesson & ownership"| COURSE
    CONTENT -->|"verify student enrollment"| ENROLL
    ASSESS -->|"verify course & ownership"| COURSE
    ASSESS -->|"verify student enrollment"| ENROLL
    ASSESS -->|"student name snapshot"| USER
    CERT -->|"verify lesson completion"| ENROLL
    CERT -->|"verify required assessments passed"| ASSESS
    CERT -->|"course & instructor metadata"| COURSE
    CERT -->|"student name snapshot"| USER
```

### Key Anti-Cycle Design Decisions

1. **Course Ratings live in `enrollment-service`** (not `course-service`), because only enrolled students may review a course (`enrollment-service` owns enrollment truth). After each rating write/delete, `enrollment-service` sends an idempotent aggregate update **one way** to `course-service` (`PUT /internal/courses/{courseId}/rating-summary`).
2. **Certificate Eligibility is orchestrated in `certificate-service`**, which reads from both `enrollment-service` (lessons) and `assessment-service` (quizzes & assignments). Therefore `enrollment-service` never calls `assessment-service`.
3. **Assignment submission files live in `assessment-service`'s own MinIO bucket (`learnsphere-assessments`)**, preventing any dependency between `assessment-service` and `content-service`.
4. **Avatars** are uploaded via `content-service` (`learnsphere-materials` under `avatars/` prefix) returning a public/cacheable URL saved by the client into `user-service`. Thus `user-service` stays a pure Layer 0 leaf service with zero dependencies.

---

## 5. Authentication, Authorization & Security Architecture

### 5.1 Token Strategy

- **Access Token (JWT, `HS256`):**
  - Signed by `auth-service` using `${JWT_SECRET}` (Base64-encoded, minimum 256-bit key enforced at startup).
  - Default TTL: `15 minutes` (`${JWT_ACCESS_EXPIRATION_SECONDS:900}`).
  - Claims: `iss` (`learnsphere-auth`), `sub` (UUID `userId`), `email`, `role` (`ADMIN` | `INSTRUCTOR` | `STUDENT`), `status` (`ACTIVE`), `iat`, `exp`, `jti`.
  - Stored **in memory only** on the React frontend (never `localStorage`).
- **Refresh Token (Opaque CSPRNG, 64 bytes Base64URL):**
  - Persisted as **SHA-256 hash** in `learnsphere_auth.refresh_tokens` with `family_id`, `expires_at`, `revoked_at`, and `replaced_by_id`.
  - Default TTL: `7 days` (`${JWT_REFRESH_EXPIRATION_SECONDS:604800}`).
  - Delivered to browser via `HttpOnly; SameSite=Lax; Path=/api/v1/auth` cookie (`Secure` controlled by `${COOKIE_SECURE:false}` for local HTTP vs `true` in TLS deployments). Also optionally returned/accepted in JSON body for non-browser API clients only when `X-Client-Type: api` is not disallowed — better: always set cookie AND allow explicit request body fallback on `/refresh` & `/logout` for API testing/Swagger compatibility.
  - **Rotation & Reuse Detection:** Every `/refresh` revokes the presented token and issues a new token in the same `family_id`. Presenting an already-revoked token immediately revokes **all active tokens in that `family_id`** and returns `401 Unauthorized`.

### 5.2 Authentication & Refresh Sequence

```mermaid
sequenceDiagram
    actor U as User (Browser)
    participant FE as React SPA
    participant GW as API Gateway
    participant AS as AuthService
    participant US as UserService
    participant CS as CourseService

    U->>FE: Submit register form
    FE->>GW: POST /api/v1/auth/register
    GW->>AS: Forward request (+ X-Correlation-Id)
    AS->>AS: Validate & hash password (BCrypt 12), create user_account (tx)
    AS->>US: PUT /internal/users/{userId} (+ X-Internal-Service-Key)
    US-->>AS: 200 OK (profile upserted idempotently)
    AS-->>FE: 201 Created (+ accessToken if ACTIVE, Set-Cookie refresh_token)

    U->>FE: Navigate to protected route
    FE->>GW: GET /api/v1/courses/instructor/me (Bearer accessToken)
    GW->>GW: Verify JWT sig & exp, strip spoofed X-User-* / X-Internal-*
    GW->>CS: Forward request + Bearer JWT
    CS->>CS: Validate JWT independently, check @PreAuthorize & ownership
    CS-->>FE: 200 OK (PageResponse)

    Note over FE,AS: On 401 TOKEN_EXPIRED
    FE->>GW: POST /api/v1/auth/refresh (HttpOnly cookie)
    GW->>AS: Forward
    AS->>AS: Verify SHA-256 hash, rotate token in family_id
    AS-->>FE: 200 OK (new accessToken + rotated Set-Cookie)
    FE->>GW: Retry original request once
```

### 5.3 Defense-in-Depth Layers

1. **API Gateway (`api-gateway`):**
   - Uses Spring Cloud `2025.0.1` property prefix `spring.cloud.gateway.server.webflux.*`.
   - Strips incoming `X-Internal-Service-Key`, `X-User-Id`, `X-User-Role`, and `X-User-Email` from external requests.
   - Blocks all external requests matching `/internal/**` with `403 Forbidden`.
   - Validates Bearer JWT signature/expiration on non-public routes (fail fast at edge).
   - Injects `X-Correlation-Id` (reusing valid incoming UUID or generating new).
   - Applies explicit CORS allowlist from `${CORS_ALLOWED_ORIGINS}`.
2. **Downstream Microservices:**
   - Every service maintains its own stateless Spring Security `SecurityFilterChain`.
   - Validates Bearer JWT independently (never blindly trusts identity headers).
   - Enforces method-level RBAC (`@PreAuthorize("hasRole('INSTRUCTOR')")`, etc.).
   - Enforces **resource ownership validation** in the `@Service` layer (e.g., an `INSTRUCTOR` can only modify courses/sections/lessons/materials/quizzes/assignments where `course.instructorId == currentUser.id`; a `STUDENT` can only view/submit/download their own enrollments, attempts, submissions, and certificates; `ADMIN` has governance overrides where specified).
3. **Internal Service-to-Service Endpoints (`/internal/**`):**
   - Protected by `InternalServiceKeyFilter` comparing `X-Internal-Service-Key` against `${INTERNAL_SERVICE_KEY}` using constant-time `MessageDigest.isEqual`.
   - Inaccessible through the API Gateway.
   - OpenFeign `RequestInterceptor` automatically attaches `X-Internal-Service-Key` (only for `/internal/**` target paths) and propagates `X-Correlation-Id`.
4. **Instructor Onboarding Governance:**
   - Controlled by `${INSTRUCTOR_AUTO_APPROVE:false}`.
   - When `false`, self-registered instructors are created with status `PENDING_APPROVAL` and cannot sign in until an `ADMIN` approves them (`PATCH /api/v1/admin/users/{id}/status`).
   - Initial `ADMIN` account is seeded conditionally at `auth-service` startup only when `${ADMIN_BOOTSTRAP_EMAIL}` and `${ADMIN_BOOTSTRAP_PASSWORD}` are set and no account exists for that email.

---

## 6. Standardized API Cross-Cutting Contracts

### 6.1 Error Envelope (`ApiErrorResponse`)

All non-2xx responses from the Gateway and all 7 services use this shape:

```json
{
  "timestamp": "2026-12-26T09:15:30.123Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "One or more request fields are invalid",
  "path": "/api/v1/courses",
  "correlationId": "a7f24c9b-13e4-4a51-b9c1-8d0e3c94f123",
  "fieldErrors": [
    { "field": "title", "message": "size must be between 3 and 150" }
  ]
}
```

Standard error codes include: `VALIDATION_ERROR`, `BAD_REQUEST`, `UNAUTHORIZED`, `TOKEN_EXPIRED`, `TOKEN_INVALID`, `REFRESH_TOKEN_REUSED`, `FORBIDDEN`, `RESOURCE_NOT_FOUND`, `CONFLICT`, `DUPLICATE_RESOURCE`, `INVALID_STATE_TRANSITION`, `UNSUPPORTED_MEDIA_TYPE`, `PAYLOAD_TOO_LARGE`, `ELIGIBILITY_NOT_MET`, `DOWNSTREAM_UNAVAILABLE`, `INTERNAL_ERROR`.

### 6.2 Pagination Envelope (`PageResponse<T>`)

```json
{
  "content": [],
  "page": 0,
  "size": 12,
  "totalElements": 42,
  "totalPages": 4,
  "first": true,
  "last": false,
  "sort": "createdAt,desc"
}
```

Query parameter conventions: `page` (0-indexed, default `0`), `size` (default `12`, max `100`), `sort` (whitelisted fields only, e.g. `createdAt,desc`).

### 6.3 OpenAPI / Swagger Aggregation

- Each business service exposes `/v3/api-docs` and `/swagger-ui.html` with JWT Bearer security scheme configured.
- `api-gateway` aggregates OpenAPI docs at `http://localhost:8080/swagger-ui.html` by routing `/api-docs/<service>` to each service's `/v3/api-docs`.

---

## 7. Frontend Architecture (`learnsphere-web`)

- **Tech:** React + Vite + TypeScript + Tailwind CSS + React Router + Axios.
- **API Proxy:** Both Vite dev server (`vite.config.ts`) and production Nginx (`nginx.conf`) proxy `/api` → `api-gateway:8080` so browser requests are same-origin and `HttpOnly` refresh cookies work reliably without third-party cookie restrictions.
- **State & Networking:**
  - `AuthContext` holds `{ user, accessToken, isLoading }` in memory.
  - On app bootstrap, attempts silent `POST /api/v1/auth/refresh` using the `HttpOnly` cookie to restore session cleanly after page refresh.
  - Axios response interceptor performs **single-flight refresh** (queues concurrent 401 requests behind one refresh promise) and retries once before redirecting to `/login`.
- **UI/UX Design Direction:**
  - Clean editorial-academic palette: crisp warm-white canvas (`#F8FAFC`), elevated white surfaces (`#FFFFFF`), deep slate ink (`#0F172A`), primary indigo (`#4338CA`), secondary emerald/teal for mastery/completion (`#0D9488`), amber for ratings/pending (`#D97706`), rose for errors/destructive actions (`#E11D48`).
  - Typography: `Inter` / system sans stack with tabular numerals for metrics, scores, and prices.
  - Accessible focus rings, semantic HTML, responsive mobile drawer navigation, skeleton loaders, actionable empty states, inline validation synced to `fieldErrors`, confirmation modals for destructive/publishing actions.

### Frontend Route Map

| Route | Access | Purpose |
|---|---|---|
| `/` | Public | Landing page, featured published courses (live API), categories |
| `/courses` | Public | Course catalog with search, category, level, rating filters, sort, pagination |
| `/courses/:slugOrId` | Public | Course detail, curriculum outline, instructor bio, ratings/reviews, Enroll CTA |
| `/certificates/verify` & `/certificates/verify/:code` | Public | Public certificate authenticity checker |
| `/login` | Guest | Sign in form |
| `/register` | Guest | Student / Instructor registration |
| `/profile` | Authenticated | Edit profile, bio, avatar upload, password change |
| `/student/dashboard` | `STUDENT` | Enrolled courses progress, recent grades, earned certificates |
| `/student/my-courses` | `STUDENT` | Full enrolled courses list with filtering |
| `/learn/:courseId` | `STUDENT` | Course player: lesson viewer, material downloads/streaming, complete toggle, assessments, reviews, claim certificate |
| `/learn/:courseId/quizzes/:quizId` | `STUDENT` | Timed quiz runner & attempt result review |
| `/learn/:courseId/assignments/:assignmentId` | `STUDENT` | Assignment details, file upload submission, grade/feedback view |
| `/student/certificates` | `STUDENT` | Earned certificates gallery + PDF download |
| `/instructor/dashboard` | `INSTRUCTOR` | Course metrics, enrollment counts, pending assignment grading queue |
| `/instructor/courses` | `INSTRUCTOR` | Instructor course list (Draft/Pending/Published/Archived) |
| `/instructor/courses/new` | `INSTRUCTOR` | Create course wizard |
| `/instructor/courses/:courseId/edit` | `INSTRUCTOR` | Edit course metadata, thumbnail, sections, lessons, materials, publish request |
| `/instructor/courses/:courseId/assessments` | `INSTRUCTOR` | Build quizzes/questions & assignments; grade student submissions |
| `/instructor/courses/:courseId/students` | `INSTRUCTOR` | Enrolled student roster, progress bars, reviews & replies |
| `/admin/dashboard` | `ADMIN` | Platform overview metrics (users, courses, enrollments, certificates) |
| `/admin/users` | `ADMIN` | User directory, instructor approval queue, suspend/activate |
| `/admin/courses` | `ADMIN` | Course moderation queue (approve/publish/reject/archive) |
| `/admin/categories` | `ADMIN` | Create/edit/toggle course categories |

---

## 8. File Storage Design (MinIO)

| Bucket | Owning Service | Key Convention | Access Pattern |
|---|---|---|---|
| `learnsphere-materials` | `content-service` | `courses/{courseId}/lessons/{lessonId}/{assetId}-{sanitizedName}` | Authenticated stream/download via `content-service` after ownership/enrollment check |
| `learnsphere-materials` | `content-service` | `thumbnails/{courseId}/{assetId}-{sanitizedName}` | Public read via `content-service` endpoint (cache headers) |
| `learnsphere-materials` | `content-service` | `avatars/{userId}/{assetId}-{sanitizedName}` | Public read via `content-service` endpoint (cache headers) |
| `learnsphere-assessments` | `assessment-service` | `prompts/{assignmentId}/{fileId}-{sanitizedName}` | Enrolled student / owning instructor / admin via `assessment-service` |
| `learnsphere-assessments` | `assessment-service` | `submissions/{assignmentId}/{studentId}/{submissionId}-{sanitizedName}` | Submitting student / owning instructor / admin via `assessment-service` |
| `learnsphere-certificates` | `certificate-service` | `certificates/{year}/{certificateId}.pdf` | Owner / owning instructor / admin via `certificate-service` |

All buckets default to **private**. Filenames are sanitized and prefixed with UUIDs to prevent path traversal and object collisions.

---

## 9. Deployment & Docker Compose Topology

- Single internal Docker network: `learnsphere-net`.
- Only `frontend` (`3000`), `api-gateway` (`8080`), `eureka` (`8761` optional local debugging), and `minio-console` (`9001` optional local debugging) publish host ports in dev/demo Compose.
- `mysql` runs MySQL 8.0 with `init-databases.sql` creating 7 schemas and 7 least-privilege service accounts (each user gets grants **only** on its own database!).
- Every container defines a `healthcheck`; dependent services wait with `condition: service_healthy`.
- Named persistent volumes: `mysql_data`, `minio_data`.
- All secrets, DB passwords, MinIO credentials, JWT secret, internal service key, and bootstrap admin credentials come from `.env` (documented in `.env.example`).


---

## 7. Phase 5 Zero-Cycle Content Projection & Streaming Notes

- **DAG Preservation:** `content-service` (Layer 3) remains strictly downstream of `course-service` (Layer 1) and `enrollment-service` (Layer 2). Neither `course-service` nor `enrollment-service` calls `content-service` synchronously.
- **One-Way Projections + Outbox Retry:** When lessons or thumbnails change, `ContentSyncCoordinator` pushes readiness (`publishedLessonCount`, `contentReady`, `thumbnailUrl`) to `course-service` and the published lesson registry (`lessonId`, `requiredForCompletion`) to `enrollment-service`, falling back to `content_sync_queue` (`@Scheduled` retry) on transient failures.
- **File Security & Streaming:** `FileValidationUtil` inspects magic bytes (`ftyp`, `%PDF-`, PNG/JPEG/WebP headers, ZIP container for DOCX/PPTX, safe UTF-8 TXT) and rejects executables/scripts (`MZ`, ELF, shebang, HTML) with sanitized object keys. Native HTML5 `<video>` Range seeking uses 2-minute single-file HMAC tickets (`POST /api/content/files/{fileId}/stream-ticket` → `GET /api/content/public/stream/{fileId}?ticket=...`) so long-lived access tokens are never placed in URLs. MinIO ranges stream directly via `GetObjectArgs.offset().length()` with `HTTP 206` / `416`.


---

## 8. Phase 6 Assessment & Completion Architecture

- **Zero-Cycle DAG:** `assessment-service` (Layer 3) calls `course-service` (L1), `enrollment-service` (L2), and `user-service` (L0). No lower layer calls `assessment-service`.
- **Reliable One-Way Projections:** `AssessmentSyncCoordinator` pushes course requirement registries and student passing results to `enrollment-service` with `assessment_sync_queue` (`@Scheduled` retry outbox) and `sourceVersion` stale-update protection.
- **Authoritative Server-Side Progress Formula:**
  - `totalRequired = requiredPublishedLessons + requiredPublishedAssignments + requiredPublishedQuizzes`
  - `completedRequired = completedRequiredLessons + passedRequiredAssignments + passedRequiredQuizzes`
  - `overallProgress = totalRequired == 0 ? 0.00 : round2(min(completedRequired, totalRequired) * 100 / totalRequired)`
  - Courses with zero required activities never auto-complete; optional activities, ungraded submissions, and failed attempts never count.
  - When `totalRequired > 0 && completedRequired >= totalRequired && assessmentsSynced`, `enrollment.status` transitions to `COMPLETED`, persisting `course_completion_records` and `course_completion_history` for future Phase 7 `CertificateService`.
- **Security Controls:** Magic-byte & safe ZIP validation (`AssessmentFileValidator` — no path traversal, zip bombs, or executables), never executes uploaded code, private MinIO bucket `learnsphere-assessments`, server-controlled quiz deadlines with auto-submit, and zero `isCorrect`/`explanation` leakage during active attempts.


---

## 9. Phase 7 Certificate Orchestration
- Layer-4 leaf orchestrator calling `enrollment-service` (`/internal/enrollments/certificate-eligibility`), `course-service` (`/internal/courses/{id}/summary`, `/ownership`), and `user-service` (`/internal/users/{id}/summary`). No lower layer calls `certificate-service`.
- Generates A4 Landscape PDFs with Apache PDFBox `3.0.8` + scannable ZXing `3.5.3` QR code, stores privately in MinIO `learnsphere-certificates`, and sends deduplicated SMTP notifications via Mailpit without failing issuance on mail errors.
