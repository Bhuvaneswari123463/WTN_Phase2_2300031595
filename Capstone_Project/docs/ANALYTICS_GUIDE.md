# LearnSphere Analytics Guide (Phase 8B)

## Architecture Overview
Phase 8B adds service-owned, zero-cycle analytics endpoints and formula-injection-safe CSV exports to the five domain microservices that hold analytical records—without introducing a separate analytics microservice, cross-database joins, or circular synchronous dependencies:

- **UserService (`:8082`)** — `/api/users/admin/analytics`, `/api/users/admin/analytics/export` (`ADMIN`)
- **CourseService (`:8083`)** — `/api/courses/admin/analytics`, `/api/courses/admin/analytics/export` (`ADMIN`), `/api/courses/instructor/analytics`, `/api/courses/instructor/analytics/export` (`INSTRUCTOR`)
- **EnrollmentService (`:8084`)** — `/api/enrollments/analytics/me` (`STUDENT`), `/api/enrollments/analytics/instructor` (`INSTRUCTOR`), `/api/enrollments/analytics/admin` (`ADMIN`), `/api/enrollments/analytics/export/{me|instructor|admin}`
- **AssessmentService (`:8086`)** — `/api/assessments/analytics/me` (`STUDENT`), `/api/assessments/analytics/instructor` (`INSTRUCTOR`), `/api/assessments/analytics/admin` (`ADMIN`), `/api/assessments/analytics/export/{me|instructor|admin}`
- **CertificateService (`:8087`)** — `/api/certificates/analytics/me` (`STUDENT`), `/api/certificates/analytics/admin` (`ADMIN`), `/api/certificates/analytics/export/{me|admin}`

## Frontend Dashboards (Recharts)
All analytics routes are lazy-loaded; Recharts is isolated in its own async chunk (`AnalyticsComponents-*.js`).
- **Student Analytics (`/student/analytics`)**: 8 KPIs, 6 charts (course progress comparison, weekly lesson activity, course status donut, required activity completion, assignment scores, quiz performance trend), per-course required activity breakdown, merged recent activity feed, CSV exports.
- **Instructor Analytics (`/instructor/analytics`)**: Owned-course selector, 5 KPIs distinguishing unique students vs total enrollments, 8 charts, transparent **Students Requiring Attention** table, searchable/filterable/sortable Student Performance Table, CSV exports.
- **Admin Platform Analytics (`/admin/analytics`)**: 8 platform KPIs, 10 charts across users, courses, enrollments, assessments, and certificates, top-rated courses with sample counts, recent certificates, CSV exports.

## Security & Export Hardening
- Every analytics endpoint enforces JWT authentication (`401`) and role/ownership checks (`403`).
- `startDate` and `endDate` (ISO `yyyy-MM-dd`, UTC) are validated (`startDate <= endDate`, else `400`).
- All CSV exports sanitize cells starting with `=`, `+`, `-`, `@`, `\t`, or `\r` by prefixing `'`, properly escape RFC 4180 quotes, and set `Content-Disposition: attachment` and `X-Content-Type-Options: nosniff`.
