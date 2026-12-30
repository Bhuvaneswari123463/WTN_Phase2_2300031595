# LearnSphere — API Contracts

All external APIs are routed through **API Gateway** (`http://localhost:8080`) under `/api/v1/**`.
All `/internal/**` endpoints are **blocked at the Gateway** and require `X-Internal-Service-Key` between services.

---

## 1. Conventions

- **Base URL:** `http://localhost:8080/api/v1`
- **Auth Header:** `Authorization: Bearer <accessToken>`
- **Correlation Header:** `X-Correlation-Id: <uuid>` (returned on all responses)
- **Pagination Params:** `?page=0&size=12&sort=createdAt,desc` → returns `PageResponse<T>`
- **Errors:** Standardized `ApiErrorResponse` (see `ARCHITECTURE.md` §6.1)
- **Roles:** `PUBLIC`, `AUTH` (any active authenticated role), `STUDENT`, `INSTRUCTOR`, `ADMIN`, `INTERNAL` (service-to-service only)

---

## 2. AuthService (`/api/v1/auth`, `/api/v1/admin/auth`)

| Method | Path | Access | Summary |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | `PUBLIC` | Register `STUDENT` or `INSTRUCTOR`; provisions profile in UserService. Returns `201`. |
| `POST` | `/api/v1/auth/login` | `PUBLIC` | Authenticate email/password; sets `HttpOnly` refresh cookie + returns `accessToken` & user summary. |
| `POST` | `/api/v1/auth/refresh` | `PUBLIC` | Rotate refresh token (cookie or optional body); returns new `accessToken` + rotated cookie. |
| `POST` | `/api/v1/auth/logout` | `PUBLIC` | Revoke refresh token & clear cookie. Returns `204`. |
| `GET` | `/api/v1/auth/me` | `AUTH` | Return current authenticated account summary. |
| `POST` | `/api/v1/auth/change-password` | `AUTH` | Verify current password, update BCrypt hash, revoke existing refresh tokens. |
| `PATCH` | `/api/v1/admin/auth/users/{userId}/status` | `ADMIN` | Approve (`ACTIVE`) or suspend (`SUSPENDED`) account; revokes tokens on suspend; syncs UserService. |
| `GET` | `/api/v1/admin/auth/stats` | `ADMIN` | Account counts by role and status (incl. pending instructor approvals). |

---

## 3. UserService (`/api/v1/users`, `/api/v1/admin/users`)

| Method | Path | Access | Summary |
|---|---|---|---|
| `GET` | `/api/v1/users/me` | `AUTH` | Get current user's profile. |
| `PUT` | `/api/v1/users/me` | `AUTH` | Update profile (full name, headline, bio, expertise, links, timezone, emailNotifications). |
| `GET` | `/api/v1/users/instructors/{userId}` | `PUBLIC` | Public instructor profile card (name, headline, bio, expertise, avatarUrl, links). |
| `GET` | `/api/v1/admin/users` | `ADMIN` | Paginated/filtered/sorted user directory (`?role=&status=&search=&page=&size=&sort=`). |
| `GET` | `/api/v1/admin/users/{userId}` | `ADMIN` | Admin view of user profile. |
| `PUT` | `/internal/users/{userId}` | `INTERNAL` | Idempotent upsert profile created/updated by AuthService. |
| `PATCH` | `/internal/users/{userId}/status` | `INTERNAL` | Sync account status from AuthService. |
| `GET` | `/internal/users/{userId}/summary` | `INTERNAL` | Lightweight `{ userId, fullName, role, accountStatus, avatarUrl }`. |

---

## 4. CourseService (`/api/courses`, `/internal/courses`) — Implemented (Phase 3)

### Categories
| Method | Path | Access | Summary |
|---|---|---|---|
| `GET` | `/api/courses/categories` | `PUBLIC` | List active categories (optional `?includeInactive=true` for `ADMIN`). |
| `POST` | `/api/courses/categories` | `ADMIN` | Create category. |
| `PUT` | `/api/courses/categories/{categoryId}` | `ADMIN` | Update category name/slug/description/active flag. |
| `DELETE` | `/api/courses/categories/{categoryId}` | `ADMIN` | Delete unused category or deactivate category in use. |

### Public Catalog, Instructor Authoring & Lifecycle
| Method | Path | Access | Summary |
|---|---|---|---|
| `GET` | `/api/courses` | `PUBLIC` | Search/filter/sort/paginate **PUBLISHED** courses (`?q=&categoryId=&difficulty=&language=&page=&size=&sort=`). |
| `GET` | `/api/courses/{idOrSlug}` | `PUBLIC` (`PUBLISHED`) / Owner or `ADMIN` (`DRAFT`/`ARCHIVED`) | Course detail with learning outcomes, prerequisites, and ordered curriculum sections. |
| `GET` | `/api/courses/instructor/me` | `INSTRUCTOR` | Paginated courses owned by authenticated instructor (`?status=&q=&page=&size=&sort=`). |
| `POST` | `/api/courses` | `INSTRUCTOR` (active & approved via UserService) | Create `DRAFT` course (`201 Created`); records publication history. |
| `PUT` | `/api/courses/{courseId}` | `INSTRUCTOR` (owner) / `ADMIN` | Update metadata, outcomes, and prerequisites. |
| `DELETE` | `/api/courses/{courseId}` | `INSTRUCTOR` (owner) / `ADMIN` | Delete eligible `DRAFT` course only (`409 INVALID_STATE_TRANSITION` otherwise). |
| `GET` | `/api/courses/{courseId}/readiness` | `INSTRUCTOR` (owner) / `ADMIN` | Publication readiness checklist (includes `ContentReadinessProvider` hook for future ContentService integration). |
| `POST` | `/api/courses/{courseId}/publish` | `INSTRUCTOR` (owner, approved) / `ADMIN` | Publish ready course; records publication history. |
| `POST` | `/api/courses/{courseId}/archive` | `INSTRUCTOR` (owner) / `ADMIN` | Archive course; records publication history. |
| `GET` | `/api/courses/{courseId}/history` | `INSTRUCTOR` (owner) / `ADMIN` | Publication history audit trail. |

### Curriculum Sections
| Method | Path | Access | Summary |
|---|---|---|---|
| `GET` | `/api/courses/{courseId}/sections` | `PUBLIC` (`PUBLISHED`) / Owner or `ADMIN` | Ordered list of curriculum sections. |
| `POST` | `/api/courses/{courseId}/sections` | `INSTRUCTOR` (owner) / `ADMIN` | Add section. |
| `PUT` | `/api/courses/{courseId}/sections/{sectionId}` | `INSTRUCTOR` (owner) / `ADMIN` | Update section. |
| `DELETE` | `/api/courses/{courseId}/sections/{sectionId}` | `INSTRUCTOR` (owner) / `ADMIN` | Delete section and compact positions. |
| `PUT` | `/api/courses/{courseId}/sections/reorder` | `INSTRUCTOR` (owner) / `ADMIN` | Two-phase atomic section reorder matching exact course section IDs. |

### Admin Course Moderation & Internal
| Method | Path | Access | Summary |
|---|---|---|---|
| `GET` | `/api/courses/admin` | `ADMIN` | All courses across all statuses with search/category/difficulty/status filters & pagination. |
| `PATCH` | `/api/courses/admin/{courseId}/moderate` | `ADMIN` | Moderate status (`DRAFT`/`PUBLISHED`/`ARCHIVED`) with audit note recorded in `course_publication_history`. |
| `GET` | `/internal/courses/{courseId}/exists` | `INTERNAL` | Course existence & status check (`X-Internal-Service-Key`). |
| `GET` | `/internal/courses/{courseId}/summary` | `INTERNAL` | Course summary (`exists, id, title, slug, instructorId, instructorName, status, sectionCount, estimatedDurationMinutes`). |
| `GET` | `/internal/courses/{courseId}/ownership` | `INTERNAL` | `?instructorId=` → `{ courseId, instructorId, owner }`. |
| `GET` | `/internal/courses/{courseId}/sections/{sectionId}/validate` | `INTERNAL` | Validate section belongs to course. |
| `PUT` | `/internal/courses/{courseId}/rating-summary` | `INTERNAL` | One-way aggregate rating sync `{ averageRating, ratingCount }` from `enrollment-service`. |

---

## 5. EnrollmentService (`/api/enrollments`, `/internal/enrollments`) — Implemented (Phase 4)

### Student Enrollments & Progress Foundation
| Method | Path | Access | Summary |
|---|---|---|---|
| `POST` | `/api/enrollments` | `STUDENT` | Idempotent free enroll `{ courseId }`. Returns `201` (new) or `200` (existing active/completed or reactivated from `CANCELLED`). Rejects non-`PUBLISHED` courses with `409 COURSE_NOT_PUBLISHED`. |
| `GET` | `/api/enrollments/my-courses` | `STUDENT` | Paginated enrolled courses (`?status=&q=&page=&size=&sort=`). |
| `GET` | `/api/enrollments/{id}` | `STUDENT` (owner) / `INSTRUCTOR` (course owner) / `ADMIN` | Enrollment detail with snapshots and progress. |
| `GET` | `/api/enrollments/{id}/history` | `STUDENT` (owner) / `INSTRUCTOR` (course owner) / `ADMIN` | Enrollment status audit history. |
| `GET` | `/api/enrollments/course/{courseId}/status` | `STUDENT` | Eligibility & current enrollment status. |
| `GET` | `/api/enrollments/course/{courseId}/resume` | `STUDENT` (enrolled) | Resume learning state (`contentReady: false` until Phase 5). |
| `PATCH` | `/api/enrollments/{id}/cancel` | `STUDENT` (owner, 0% progress) / `ADMIN` | Cancel eligible `ACTIVE` enrollment. |
| `GET` | `/api/enrollments/course/{courseId}/progress` | `STUDENT` (enrolled) | Server-calculated progress summary & verified completed lessons. |
| `PUT` | `/api/enrollments/course/{courseId}/lessons/{lessonId}/progress` | `STUDENT` (enrolled) | Toggle lesson completion via `LessonValidationProvider` (rejects unverified/arbitrary IDs with `409 CONTENT_NOT_READY` until Phase 5). |

### Reviews & Ratings
| Method | Path | Access | Summary |
|---|---|---|---|
| `GET` | `/api/enrollments/courses/{courseId}/reviews` | `PUBLIC` | Paginated active reviews + `averageRating`, `ratingCount`, and `distribution` (`1..5`). |
| `POST` | `/api/enrollments/courses/{courseId}/reviews` | `STUDENT` (enrolled) | Submit review `{ rating: 1..5, comment }` (HTML-sanitized); syncs aggregate rating to `course-service` with retry queue. |
| `PUT` | `/api/enrollments/reviews/{reviewId}` | `STUDENT` (author) | Edit own review; recalculates & syncs rating. |
| `DELETE` | `/api/enrollments/reviews/{reviewId}` | `STUDENT` (author) / `ADMIN` | Soft-delete review; recalculates & syncs rating. |
| `POST` | `/api/enrollments/reviews/{reviewId}/reply` | `INSTRUCTOR` (course owner) / `ADMIN` | Create/update instructor reply (cannot alter student rating). |

### Instructor & Admin
| Method | Path | Access | Summary |
|---|---|---|---|
| `GET` | `/api/enrollments/course/{courseId}/students` | `INSTRUCTOR` (owner) / `ADMIN` | Paginated enrolled students (minimal PII) with search & status filter. |
| `GET` | `/api/enrollments/course/{courseId}/statistics` | `INSTRUCTOR` (owner) / `ADMIN` | Enrollment counts, avg progress, avg rating & count. |
| `GET` | `/api/enrollments/instructor/courses/statistics` | `INSTRUCTOR` | Aggregated enrollment counts across owned courses. |
| `GET` | `/api/enrollments/instructor/reviews` | `INSTRUCTOR` | Paginated reviews across owned courses (`?courseId=&rating=&page=&size=`). |
| `GET` | `/api/enrollments/admin` | `ADMIN` | Search/filter/paginate all enrollments. |
| `GET` | `/api/enrollments/admin/statistics` | `ADMIN` | Platform totals (`total/active/completed/cancelled`, active reviews, pending rating syncs). |

### Internal (`/internal/enrollments/**` — `X-Internal-Service-Key` required)
| Method | Path | Summary |
|---|---|---|
| `GET` | `/internal/enrollments/check` | `?studentId=&courseId=` → `{ enrolled, enrollmentId, status }`. |
| `GET` | `/internal/enrollments/access` | `?studentId=&courseId=` → `{ hasAccess, status, enrollmentId }`. |
| `GET` | `/internal/enrollments/summary` | `?studentId=&courseId=` → `{ exists, enrollmentId, status, enrolledAt, completedAt }`. |
| `GET` | `/internal/enrollments/progress-summary` | `?studentId=&courseId=` → `{ exists, enrollmentId, completed, progressPercentage, completedLessonsCount, totalLessons, contentValidated, completedAt }`. |
| `GET` | `/internal/enrollments/assessment-eligibility` | `?studentId=&courseId=` → `{ eligible, enrollmentId, reason }`. |
| `GET` | `/internal/enrollments/certificate-eligibility` | `?studentId=&courseId=` → honest eligibility status (`false` pending Phases 5–6). |

---

## 6. ContentService (`/api/v1/content`)

| Method | Path | Access | Summary |
|---|---|---|---|
| `POST` | `/api/v1/content/courses/{courseId}/lessons/{lessonId}/materials` | `INSTRUCTOR` (owner) / `ADMIN` | Multipart upload (`file`, `title`, `description`, `isPreview`, `displayOrder`). Allowed: PDF, MP4, WebM, PNG, JPEG, WEBP, PPTX, DOCX, ZIP (validated magic/MIME + max size via env). |
| `GET` | `/api/v1/content/courses/{courseId}/lessons/{lessonId}/materials` | `AUTH` / `PUBLIC` (preview metadata) | List materials metadata for a lesson. |
| `GET` | `/api/v1/content/materials/{materialId}/download` | `AUTH` (enrolled / owner / admin) or `PUBLIC` if `isPreview=true` | Stream file with `Content-Type`, `Content-Disposition`, range request support (`206`) for videos. |
| `PATCH` | `/api/v1/content/materials/{materialId}` | `INSTRUCTOR` (owner) / `ADMIN` | Update title, description, isPreview, displayOrder. |
| `DELETE` | `/api/v1/content/materials/{materialId}` | `INSTRUCTOR` (owner) / `ADMIN` | Delete DB row and MinIO object. |
| `POST` | `/api/v1/content/courses/{courseId}/thumbnail` | `INSTRUCTOR` (owner) / `ADMIN` | Upload course thumbnail image (PNG/JPEG/WEBP, max 5 MB); returns public URL. |
| `GET` | `/api/v1/content/public/thumbnails/{assetId}` | `PUBLIC` | Stream course thumbnail image with cache headers. |
| `POST` | `/api/v1/content/avatars/me` | `AUTH` | Upload current user's avatar image (PNG/JPEG/WEBP, max 2 MB); returns public URL. |
| `GET` | `/api/v1/content/public/avatars/{assetId}` | `PUBLIC` | Stream user avatar image with cache headers. |

---

## 7. AssessmentService (`/api/v1/assessments`)

### Quizzes
| Method | Path | Access | Summary |
|---|---|---|---|
| `POST` | `/api/v1/assessments/courses/{courseId}/quizzes` | `INSTRUCTOR` (owner) / `ADMIN` | Create quiz. |
| `PUT` | `/api/v1/assessments/quizzes/{quizId}` | `INSTRUCTOR` (owner) / `ADMIN` | Update quiz settings/published flag. |
| `DELETE` | `/api/v1/assessments/quizzes/{quizId}` | `INSTRUCTOR` (owner) / `ADMIN` | Delete quiz (when no attempts or admin override). |
| `POST` | `/api/v1/assessments/quizzes/{quizId}/questions` | `INSTRUCTOR` (owner) / `ADMIN` | Add question with options. |
| `PUT` | `/api/v1/assessments/questions/{questionId}` | `INSTRUCTOR` (owner) / `ADMIN` | Update question & options. |
| `DELETE` | `/api/v1/assessments/questions/{questionId}` | `INSTRUCTOR` (owner) / `ADMIN` | Delete question. |
| `GET` | `/api/v1/assessments/courses/{courseId}/quizzes` | `AUTH` (enrolled / owner / admin) | List quizzes (students see published only, without answer keys). |
| `GET` | `/api/v1/assessments/quizzes/{quizId}` | `AUTH` (enrolled / owner / admin) | Quiz detail (`isCorrect` **stripped** for students!). |
| `POST` | `/api/v1/assessments/quizzes/{quizId}/attempts` | `STUDENT` (enrolled) | Start attempt (enforces `maxAttempts`, computes `expiresAt`). |
| `POST` | `/api/v1/assessments/attempts/{attemptId}/submit` | `STUDENT` (owner) | Submit selected options; server auto-grades & checks timer. |
| `GET` | `/api/v1/assessments/quizzes/{quizId}/attempts/me` | `STUDENT` | Current student's attempt history for quiz. |
| `GET` | `/api/v1/assessments/attempts/{attemptId}` | `STUDENT` (owner) / `INSTRUCTOR` (owner) / `ADMIN` | Detailed graded attempt review. |

### Assignments & Submissions
| Method | Path | Access | Summary |
|---|---|---|---|
| `POST` | `/api/v1/assessments/courses/{courseId}/assignments` | `INSTRUCTOR` (owner) / `ADMIN` | Create assignment (multipart or JSON with optional prompt file). |
| `PUT` | `/api/v1/assessments/assignments/{assignmentId}` | `INSTRUCTOR` (owner) / `ADMIN` | Update assignment details/published flag. |
| `DELETE` | `/api/v1/assessments/assignments/{assignmentId}` | `INSTRUCTOR` (owner) / `ADMIN` | Delete assignment. |
| `GET` | `/api/v1/assessments/courses/{courseId}/assignments` | `AUTH` (enrolled / owner / admin) | List assignments (published only for students). |
| `GET` | `/api/v1/assessments/assignments/{assignmentId}/prompt-file` | `AUTH` (enrolled / owner / admin) | Download optional prompt attachment. |
| `POST` | `/api/v1/assessments/assignments/{assignmentId}/submissions` | `STUDENT` (enrolled) | Submit text response and/or file attachment (multipart). |
| `GET` | `/api/v1/assessments/assignments/{assignmentId}/submissions/me` | `STUDENT` | Current student's submission & grade/feedback. |
| `GET` | `/api/v1/assessments/assignments/{assignmentId}/submissions` | `INSTRUCTOR` (owner) / `ADMIN` | Paginated submissions for grading (`?status=&page=&size=`). |
| `GET` | `/api/v1/assessments/submissions/{submissionId}/file` | `STUDENT` (owner) / `INSTRUCTOR` (owner) / `ADMIN` | Download submitted file from MinIO. |
| `PATCH` | `/api/v1/assessments/submissions/{submissionId}/grade` | `INSTRUCTOR` (owner) / `ADMIN` | Grade submission `{ score, status: GRADED\|RETURNED, feedback }`. |
| `GET` | `/api/v1/assessments/instructor/pending-count` | `INSTRUCTOR` | Pending ungraded submissions count for instructor dashboard. |

### Internal
| Method | Path | Access | Summary |
|---|---|---|---|
| `GET` | `/internal/assessments/completion-summary` | `INTERNAL` | `?studentId=&courseId=` → `{ requiredQuizzesCount, passedQuizzesCount, requiredAssignmentsCount, passedAssignmentsCount, allRequiredPassed, averageScore }`. |

---

## 8. CertificateService (`/api/v1/certificates`)

| Method | Path | Access | Summary |
|---|---|---|---|
| `GET` | `/api/v1/certificates/courses/{courseId}/eligibility` | `STUDENT` | Check live eligibility breakdown (lesson %, quizzes passed, assignments passed). |
| `POST` | `/api/v1/certificates/courses/{courseId}/issue` | `STUDENT` (enrolled) | Verify eligibility, idempotently generate & store PDF via PDFBox + MinIO. Returns `201` or `200` (if already issued) or `409 ELIGIBILITY_NOT_MET`. |
| `GET` | `/api/v1/certificates/me` | `STUDENT` | Paginated list of earned certificates. |
| `GET` | `/api/v1/certificates/{certificateId}/download` | `STUDENT` (owner) / `INSTRUCTOR` (course owner) / `ADMIN` | Stream PDF certificate (`application/pdf`). |
| `GET` | `/api/v1/certificates/verify/{certificateCode}` | `PUBLIC` | Public verification returning validity, learner name snapshot, course title snapshot, instructor name, completion date, issued date, and revocation status. |
| `PATCH` | `/api/v1/admin/certificates/{certificateId}/revoke` | `ADMIN` | Revoke certificate with reason. |
| `GET` | `/api/v1/admin/certificates/stats` | `ADMIN` | Total issued and revoked certificates. |


---

## 7. Phase 5 — Implemented ContentService Endpoints & Streaming Contracts

All public endpoints remain accessible without JWT; all other endpoints validate JWTs independently and verify course ownership, admin role, or active student enrollment.

| Method | Path | Auth | Notes |
|---|---|---|---|
| `POST` | `/api/content/lessons` | `INSTRUCTOR`, `ADMIN` | Create draft lesson inside a verified course section. |
| `GET` | `/api/content/lessons/{lessonId}` | Owner / Admin / Enrolled | Lesson detail & materials (rejects unenrolled students `403`). |
| `PUT` | `/api/content/lessons/{lessonId}` | `INSTRUCTOR`, `ADMIN` | Update lesson metadata/content (owner/admin only). |
| `DELETE` | `/api/content/lessons/{lessonId}` | `INSTRUCTOR`, `ADMIN` | Delete lesson, remove MinIO objects, sync readiness/registry. |
| `PATCH` | `/api/content/lessons/{lessonId}/publish` | `INSTRUCTOR`, `ADMIN` | Publish/unpublish lesson & push one-way projections. |
| `GET` | `/api/content/courses/{courseId}/lessons` | Owner / Admin / Enrolled | Ordered lessons for course workspace or editor. |
| `GET` | `/api/content/sections/{sectionId}/lessons` | Owner / Admin / Enrolled | Ordered lessons within section. |
| `PATCH` | `/api/content/sections/{sectionId}/reorder` | `INSTRUCTOR`, `ADMIN` | Atomic two-phase lesson reordering. |
| `POST` | `/api/content/lessons/{lessonId}/materials` | `INSTRUCTOR`, `ADMIN` | Multipart upload (magic-byte + MIME + size validated) to MinIO. |
| `POST` | `/api/content/courses/{courseId}/thumbnail` | `INSTRUCTOR`, `ADMIN` | Upload course thumbnail PNG/JPEG/WebP (max 5 MB) & sync URL. |
| `DELETE` | `/api/content/files/{fileId}` | `INSTRUCTOR`, `ADMIN` | Delete material record & MinIO object. |
| `POST` | `/api/content/files/{fileId}/stream-ticket` | Owner / Admin / Enrolled | Issue 2-min single-file HMAC ticket (`aud=learnsphere-stream`). |
| `GET` | `/api/content/public/stream/{fileId}?ticket=...` | Ticket | Native HTML5 `<video>` streaming with HTTP `206` / `416` Range. |
| `GET` | `/api/content/files/{fileId}/stream` | Owner / Admin / Enrolled | Direct Bearer-authenticated HTTP `206` Range stream. |
| `GET` | `/api/content/files/{fileId}/download` | Owner / Admin / Enrolled | Safe `Content-Disposition: attachment` download. |
| `GET` | `/api/content/public/courses/{courseId}/outline` | Public | Published course lesson outline (metadata only, no private URLs). |
| `GET` | `/api/content/public/lessons/{lessonId}` | Public | Designated `previewEnabled=true` published lesson only (`403` otherwise). |
| `GET` | `/api/content/public/lessons/{lessonId}/preview/{fileId}` | Public | Public preview media streaming with HTTP `206` Range. |
| `GET` | `/api/content/public/thumbnails/{assetId}` | Public | Course thumbnail streaming (`Cache-Control: public, max-age=3600`). |
| `POST` | `/api/content/avatars/me` | Authenticated | Preserved Phase 2 avatar upload (max 2 MB). |
| `GET` | `/api/content/public/avatars/{assetId}` | Public | Preserved Phase 2 public avatar stream. |

### Phase 5 Internal One-Way Projection Endpoints (Gateway-Blocked)
- `PUT /internal/courses/{courseId}/content-readiness` (`X-Internal-Service-Key`): receives `{ publishedLessonCount, contentReady, thumbnailUrl }` from `content-service`.
- `PUT /internal/enrollments/courses/{courseId}/lessons/sync` (`X-Internal-Service-Key`): receives full published lesson registry (`lessonId`, `requiredForCompletion`, `published`) from `content-service`.


---

## 8. Phase 6 — Implemented AssessmentService & Completion Endpoints

All `/api/assessments/**` routes require a valid JWT and enforce role + resource ownership / active enrollment checks.

| Method | Path | Auth | Notes |
|---|---|---|---|
| `POST` | `/api/assessments/assignments` | `INSTRUCTOR`, `ADMIN` | Create DRAFT assignment. |
| `GET` | `/api/assessments/assignments/{assignmentId}` | Owner / Admin / Enrolled | Assignment details & attachments. |
| `PUT` | `/api/assessments/assignments/{assignmentId}` | `INSTRUCTOR`, `ADMIN` | Edit assignment (protects marks after submissions). |
| `DELETE` | `/api/assessments/assignments/{assignmentId}` | `INSTRUCTOR`, `ADMIN` | Delete eligible DRAFT assignment. |
| `PATCH` | `/api/assessments/assignments/{assignmentId}/publish` | `INSTRUCTOR`, `ADMIN` | Publish & push requirement registry to EnrollmentService. |
| `PATCH` | `/api/assessments/assignments/{assignmentId}/archive` | `INSTRUCTOR`, `ADMIN` | Archive & sync requirement registry. |
| `POST` | `/api/assessments/assignments/{assignmentId}/attachments` | `INSTRUCTOR`, `ADMIN` | Upload instructor attachment to `learnsphere-assessments`. |
| `GET` | `/api/assessments/courses/{courseId}/assignments` | Owner / Admin / Enrolled | Published assignments for students; all for owner/admin. |
| `GET` | `/api/assessments/courses/{courseId}/my-assignments` | `STUDENT` | Student assignment summaries with attempt/pass status. |
| `POST` | `/api/assessments/assignments/{assignmentId}/submit` | `STUDENT` | Submit text/files (`multipart/form-data` or JSON text). |
| `GET` | `/api/assessments/assignments/{assignmentId}/my-submission` | `STUDENT` | Own submission history & grades. |
| `GET` | `/api/assessments/assignments/{assignmentId}/submissions` | `INSTRUCTOR`, `ADMIN` | Paginated submissions w/ status & search filters. |
| `PATCH` | `/api/assessments/submissions/{submissionId}/grade` | `INSTRUCTOR`, `ADMIN` | Grade submission (backend pass/fail + audit history + sync). |
| `POST` | `/api/assessments/submissions/{submissionId}/request-revision` | `INSTRUCTOR`, `ADMIN` | Return submission for revision. |
| `GET` | `/api/assessments/files/{fileId}/download` | Owner / Admin / Enrolled (att.) | Authorized download (private submission isolation). |
| `POST` | `/api/assessments/quizzes` | `INSTRUCTOR`, `ADMIN` | Create DRAFT quiz. |
| `GET` | `/api/assessments/quizzes/{quizId}` | Owner / Admin / Enrolled | Student view hides questions & answer keys. |
| `PUT` | `/api/assessments/quizzes/{quizId}` | `INSTRUCTOR`, `ADMIN` | Update quiz configuration. |
| `GET` | `/api/assessments/courses/{courseId}/quizzes` | Owner / Admin / Enrolled | Course quizzes. |
| `POST` | `/api/assessments/quizzes/{quizId}/questions` | `INSTRUCTOR`, `ADMIN` | Add `SINGLE_CHOICE`, `MULTIPLE_CHOICE`, or `TRUE_FALSE` question. |
| `PUT` | `/api/assessments/questions/{questionId}` | `INSTRUCTOR`, `ADMIN` | Update question & options. |
| `DELETE` | `/api/assessments/questions/{questionId}` | `INSTRUCTOR`, `ADMIN` | Delete question & compact positions. |
| `PATCH` | `/api/assessments/quizzes/{quizId}/publish` | `INSTRUCTOR`, `ADMIN` | Create immutable `quiz_versions` snapshot & sync. |
| `POST` | `/api/assessments/quizzes/{quizId}/start` | `STUDENT` | Start/resume server-timed attempt (no answer keys). |
| `GET` | `/api/assessments/attempts/{attemptId}` | Owner / Staff | Fetch attempt (auto-submits if expired). |
| `PUT` | `/api/assessments/attempts/{attemptId}/answers` | `STUDENT` | Autosave answers (rejects expired attempts). |
| `POST` | `/api/assessments/attempts/{attemptId}/submit` | `STUDENT` | Idempotent server-side auto-evaluation & sync. |
| `GET` | `/api/assessments/attempts/{attemptId}/result` | Owner / Staff | Result respecting `reviewPolicy`. |
| `GET` | `/api/assessments/quizzes/{quizId}/my-attempts` | `STUDENT` | Own attempt history. |
| `GET` | `/api/assessments/quizzes/{quizId}/analytics` | `INSTRUCTOR`, `ADMIN` | Pass rate, average & highest score. |
| `GET` | `/api/assessments/courses/{courseId}/analytics` | `INSTRUCTOR`, `ADMIN` | Course assessment counts & sync backlog. |
| `GET` | `/api/assessments/instructor/statistics` | `INSTRUCTOR` | Pending grading & published assessment counts. |

### Phase 6C Internal One-Way Projection Endpoints (Gateway-Blocked)
- `PUT /internal/enrollments/courses/{courseId}/assessments/sync` (`X-Internal-Service-Key`)
- `PUT /internal/enrollments/courses/{courseId}/students/{studentId}/assessment-status` (`X-Internal-Service-Key`)
- `GET /internal/enrollments/certificate-eligibility` (`X-Internal-Service-Key`) — returns live `eligibleForCertificate`, lesson/assignment/quiz counts, and `completedAt`.


---

## 9. Phase 7 — Implemented CertificateService Endpoints

| Method | Path | Auth | Notes |
|---|---|---|---|
| `GET` | `/api/certificates/eligibility/{courseId}` | `STUDENT` | Live eligibility check (`?autoIssue=true` issues automatically). |
| `POST` | `/api/certificates/issue` | `STUDENT`, `ADMIN` | Idempotent issuance (`201` created / `200` existing / `409` ineligible). |
| `GET` | `/api/certificates/my-certificates` | `STUDENT` | Paginated student certificates. |
| `GET` | `/api/certificates/{certificateId}` | Owner / Course Instructor / Admin | Certificate details. |
| `GET` | `/api/certificates/{certificateId}/download` | Owner / Course Instructor / Admin | Streams PDF (`Content-Disposition: attachment`). |
| `GET` | `/api/certificates/courses/{courseId}` | Course Instructor / Admin | Certificates issued for course. |
| `GET` | `/api/certificates/verify/{identifier}` | **Public** | Minimum public info by verification code or certificate number (no PII). |
| `GET` | `/api/certificates/admin` | `ADMIN` | Search & status filter across all certificates. |
| `GET` | `/api/certificates/admin/statistics` | `ADMIN` | Total, issued, and revoked counts. |
| `PATCH` | `/api/certificates/admin/{certificateId}/revoke` | `ADMIN` | Revoke with required reason + audit log. |
