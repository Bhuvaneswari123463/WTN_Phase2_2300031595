# LearnSphere LMS

### A Full-Stack, Microservices-Based Learning Management System

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-green)
![React](https://img.shields.io/badge/React-TypeScript-blue)
![MySQL](https://img.shields.io/badge/MySQL-9.1-blue)
![MinIO](https://img.shields.io/badge/Storage-MinIO-red)
![Architecture](https://img.shields.io/badge/Architecture-Microservices-purple)
![Tests](https://img.shields.io/badge/Test%20Reports-124%20Passed-brightgreen)
![Status](https://img.shields.io/badge/Status-Phase%208B%20Completed-success)

## Overview

LearnSphere is a full-stack Learning Management System designed to provide an integrated digital learning experience for students, instructors and administrators.

The platform enables instructors to create and publish courses, manage multimedia learning materials, conduct assessments and evaluate student performance. Students can enroll in courses, access learning materials, submit assignments, attempt quizzes, track their progress and earn verifiable PDF certificates.

Built using Java Spring Boot microservices and React TypeScript, LearnSphere incorporates distributed service communication, role-based security, private object storage, automated assessment evaluation and interactive analytics.

---

## Key Highlights

| Metric | Result |
|---|---|
| Business Microservices | 7 |
| Backend Application Modules | 9 |
| Isolated MySQL Databases | 7 |
| Passing Backend Test Reports | 124 |
| Phase 8B Live API, CSV and RBAC Checks | 54/54 |
| Healthy Runtime Components | 13/13 |
| Eureka Application Registrations | 8/8 |
| Interactive Analytics Charts | 24 |
| User Roles | 3 |
| Responsive Browser Verification | Passed |

---

## Features

### Student

- Secure registration and authentication.
- Browse, search and filter published courses.
- Enroll in available courses.
- Access personalized learning dashboards.
- Watch videos with secure HTTP Range streaming.
- Read text lessons and download learning materials.
- Resume learning from previous activity.
- Submit assignments and supporting files.
- Attempt timed online quizzes.
- View automatically evaluated quiz results.
- Access assignment grades and instructor feedback.
- Track lesson and overall course progress.
- Earn downloadable PDF certificates.
- Verify certificates through QR codes.
- Submit course ratings and reviews.
- View personal learning analytics.
- Export authorized learning reports.

### Instructor

- Instructor registration and administrator approval.
- Create, update and publish courses.
- Organize curriculum sections and lessons.
- Upload videos, documents and course thumbnails.
- Configure required and optional learning activities.
- Create and publish assignments.
- Review student submissions.
- Grade assignments and provide feedback.
- Build timed quizzes with multiple question types.
- Monitor enrolled students.
- Analyze course completion and assessment performance.
- View ratings and respond to reviews.
- Export course performance reports.

### Administrator

- Platform-wide administration dashboard.
- Student and instructor account management.
- Instructor approval and rejection.
- Account activation and deactivation.
- Course moderation.
- Category management.
- Enrollment monitoring.
- Certificate management and revocation.
- Platform-wide analytics.
- User registration and enrollment trends.
- Authorized CSV report exports.

---

## Technology Stack

| Layer | Technologies |
|---|---|
| Programming Language | Java 21, TypeScript |
| Backend | Spring Boot 3, Spring MVC |
| Frontend | React, Vite, Tailwind CSS |
| Security | Spring Security, JWT, BCrypt |
| Microservices | Spring Cloud |
| API Gateway | Spring Cloud Gateway |
| Service Discovery | Netflix Eureka |
| Service Communication | OpenFeign |
| Database | MySQL 9.1 |
| ORM | Spring Data JPA, Hibernate |
| Database Migrations | Flyway |
| Object Storage | MinIO |
| Email Testing | Mailpit |
| PDF Generation | Apache PDFBox |
| QR Code Generation | ZXing |
| Data Visualization | Recharts |
| UI Icons | Lucide React |
| HTTP Client | Axios |
| Backend Build Tool | Maven |
| Testing | JUnit, Spring Boot Test, Playwright |
| Version Control | Git and GitHub |
| Local Automation | PowerShell |

---

## System Architecture

LearnSphere follows a distributed microservices architecture with independent service responsibilities and isolated databases.

```mermaid
flowchart TD
    UI["React + TypeScript Frontend"]
    GW["Spring Cloud API Gateway"]
    DS["Eureka Discovery Server"]

    UI --> GW

    GW --> AUTH["Auth Service"]
    GW --> USER["User Service"]
    GW --> COURSE["Course Service"]
    GW --> ENROLL["Enrollment Service"]
    GW --> CONTENT["Content Service"]
    GW --> ASSESS["Assessment Service"]
    GW --> CERT["Certificate Service"]

    GW -. Service Discovery .-> DS

    AUTH --> ADB[("Auth DB")]
    USER --> UDB[("Users DB")]
    COURSE --> CDB[("Courses DB")]
    ENROLL --> EDB[("Enrollments DB")]
    CONTENT --> LDB[("Content DB")]
    ASSESS --> SDB[("Assessments DB")]
    CERT --> XDB[("Certificates DB")]

    CONTENT --> MINIO["MinIO Object Storage"]
    ASSESS --> MINIO
    CERT --> MINIO

    AUTH --> MAIL["Mailpit"]
    CERT --> MAIL
```

### Architecture Principles

- Database-per-service architecture.
- Independent business service responsibilities.
- Centralized API Gateway.
- Dynamic service discovery.
- REST-based service communication.
- Acyclic synchronous service dependencies.
- Reliable outbox-based synchronization.
- Service-owned analytics and aggregate queries.
- Role-based authentication and authorization.
- Forward-only database migrations.
- Independent service deployment capability.

---

## Microservices

| Service | Port | Responsibility |
|---|---:|---|
| Discovery Server | 8761 | Service registration and discovery |
| API Gateway | 8080 | Routing, authentication and request handling |
| Auth Service | 18081 | Registration, login, JWT and password recovery |
| User Service | 8082 | Profiles, user management and instructor approval |
| Course Service | 8083 | Courses, categories, sections and publication |
| Enrollment Service | 8084 | Enrollments, progress, ratings and completion |
| Content Service | 8085 | Lessons, learning materials and video streaming |
| Assessment Service | 8086 | Assignments, grading, quizzes and evaluation |
| Certificate Service | 8087 | Certificate issuance, PDF generation and verification |

### Supporting Infrastructure

| Component | Port |
|---|---:|
| React Frontend | 5173 |
| MySQLLearnSphere | 3307 |
| MinIO API | 9000 |
| MinIO Console | 9001 |
| Mailpit SMTP | 1025 |
| Mailpit Web UI | 8025 |

---

## Database Architecture

Each business microservice owns an independent MySQL database.

| Database | Responsibility |
|---|---|
| learnsphere_auth | Authentication and account credentials |
| learnsphere_users | User profiles and governance |
| learnsphere_courses | Courses, categories and curriculum sections |
| learnsphere_enrollments | Enrollments, reviews and learning progress |
| learnsphere_content | Lessons and learning material metadata |
| learnsphere_assessments | Assignments, submissions, quizzes and results |
| learnsphere_certificates | Certificates and certificate audit records |

### Database Design Highlights

- Independent database users and permissions.
- UUID-based entity identifiers.
- Flyway-managed schema migrations.
- Database-level constraints and indexes.
- Audit timestamps.
- Hibernate schema validation.
- Optimized aggregate queries.
- No direct cross-service database joins.

---

## Learning Workflow

```mermaid
flowchart TD
    A["Instructor Registration"] --> B["Admin Approval"]
    B --> C["Create Course"]
    C --> D["Add Lessons and Learning Materials"]
    D --> E["Configure Assignments and Quizzes"]
    E --> F["Publish Course"]
    F --> G["Student Enrollment"]
    G --> H["Complete Required Lessons"]
    H --> I["Submit and Pass Assignments"]
    I --> J["Attempt and Pass Quizzes"]
    J --> K{"All Requirements Satisfied?"}
    K -->|No| L["Complete Remaining Activities"]
    L --> K
    K -->|Yes| M["Course Completed"]
    M --> N["Certificate Issued"]
    N --> O["PDF Download and QR Verification"]
```

---

## Progress Tracking

LearnSphere calculates course progress on the backend using required learning activities.

**Overall Progress = Completed Required Activities / Total Required Activities × 100**

Required activities include:

- Completed required lessons.
- Passed required assignments.
- Passed required quizzes.

Optional activities do not inflate overall progress.

Submitting an assignment without passing it does not satisfy the completion requirement. Failed quiz attempts do not count toward final completion.

A student becomes eligible for a certificate only after satisfying the applicable course completion requirements.

---

## Advanced Analytics

LearnSphere includes dedicated analytics dashboards for all three user roles.

### Student Analytics

- Individual course progress.
- Weekly learning activity.
- Assignment performance.
- Quiz performance.
- Enrollment status.
- Required activity completion.

### Instructor Analytics

- Enrollment growth.
- Course-wise enrollment distribution.
- Course completion rates.
- Assignment submission statistics.
- Quiz performance.
- Student progress distribution.
- Course rating distribution.
- Students requiring attention.

### Administrator Analytics

- User registration growth.
- Student and instructor distribution.
- Account status.
- Enrollment trends.
- Course category distribution.
- Course publication statistics.
- Course completion trends.
- Certificate issuance trends.
- Platform rating statistics.
- Assessment performance summaries.

### Reporting Capabilities

- Interactive Recharts visualizations.
- Date-range filtering.
- Course-specific filtering.
- Searchable and sortable performance tables.
- Authorized CSV exports.
- CSV formula injection protection.
- Database-driven metrics.
- Indexed aggregate queries.

---

## Certificate Generation and Verification

LearnSphere automatically issues certificates to eligible students.

Certificate capabilities include:

- Unique certificate numbers.
- Professional landscape PDF certificates.
- Student and course information.
- Completion and issuance dates.
- Embedded QR codes.
- Public verification links.
- Private MinIO storage.
- Certificate issuance email notifications.
- Duplicate issuance prevention.
- Administrator revocation.
- Certificate audit records.

PDF generation is implemented using Apache PDFBox, while QR codes are generated using ZXing.

Public verification exposes only permitted certificate information.

---

## Security

LearnSphere incorporates application-level and service-level security mechanisms.

- JWT-based authentication.
- BCrypt password hashing.
- Refresh token rotation.
- HttpOnly refresh cookies.
- CSRF protection.
- Role-based access control.
- Instructor course ownership validation.
- Student enrollment authorization.
- Internal service authentication.
- Protected API Gateway routes.
- Private MinIO storage buckets.
- Short-lived video streaming tickets.
- File MIME type and signature validation.
- File size restrictions.
- Secure document downloads.
- Quiz answer-key protection.
- Server-controlled assessment deadlines.
- Certificate verification and revocation.
- CSV formula injection prevention.
- Environment-based secret management.

---

## Screenshots

Actual application screenshots are available in:

- `docs/screenshots/`
- `docs/screenshots/analytics/`

### Public Homepage

![LearnSphere Homepage](docs/screenshots/01_homepage_desktop.png)

### Student Dashboard

![Student Dashboard](docs/screenshots/06_student_dashboard.png)

### Instructor Dashboard

![Instructor Dashboard](docs/screenshots/09_instructor_dashboard.png)

### Administrator Dashboard

![Administrator Dashboard](docs/screenshots/10_admin_dashboard.png)

---

## Getting Started

### Prerequisites

Install the following software:

- Java Development Kit 21.
- Apache Maven.
- Node.js and npm.
- MySQL 9.1 or a compatible supported MySQL version.
- MinIO.
- Mailpit.
- Git.
- Windows PowerShell.

Docker is not required for the current native Windows setup.

### 1. Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/LearnSphere-LMS.git
cd LearnSphere-LMS
```

### 2. Configure Environment Variables

Create a local `.env` file using the repository's environment template, if provided.

```powershell
Copy-Item .env.example .env
```

Configure the required environment variables for:

- MySQL host and port.
- Service database credentials.
- JWT signing secret.
- Internal service authentication key.
- MinIO credentials.
- Administrator bootstrap credentials.
- Mailpit configuration.

Never commit the actual `.env` file or production credentials.

### 3. Configure Local Infrastructure

Configure the independent LearnSphere MySQL instance on port 3307.

Create the required service databases and restricted database users using the provided infrastructure scripts.

Configure native MinIO and Mailpit.

Refer to the infrastructure documentation for the exact setup procedure.

### 4. Start the Application

From the directory containing the project startup scripts:

```powershell
.\start-local.ps1
```

### 5. Verify Application Health

```powershell
.\health-check.ps1
```

### 6. Open LearnSphere

Frontend:

http://localhost:5173

API Gateway:

http://localhost:8080

Eureka Dashboard:

http://localhost:8761

MinIO Console:

http://localhost:9001

Mailpit:

http://localhost:8025

### 7. Stop the Application

```powershell
.\stop-local.ps1
```

---

## Manual Build

### Backend

From the Maven parent project directory:

```bash
mvn clean verify
```

### Frontend

```bash
cd frontend
npm install
npm run build
```

To start the frontend development server:

```bash
npm run dev
```

---

## API Overview

| API Prefix | Functionality |
|---|---|
| /api/auth | Authentication and registration |
| /api/users | User management and profiles |
| /api/courses | Course and curriculum management |
| /api/enrollments | Enrollment, progress and feedback |
| /api/content | Lessons and learning materials |
| /api/assessments | Assignments, grading and quizzes |
| /api/certificates | Certificate management and verification |

Detailed request formats, response DTOs and authorization requirements are documented in `API_CONTRACTS.md`.

---

## Testing and Quality Assurance

### Backend Verification

| Module | Passing Test Reports |
|---|---:|
| Auth Service | 20 |
| User Service | 13 |
| Course Service | 15 |
| Enrollment Service | 23 |
| Content Service | 12 |
| Assessment Service | 15 |
| Certificate Service | 8 |
| API Gateway | 15 |
| Discovery Server | 3 |
| Total | 124 |

The Phase 8B implementation report records 74 freshly executed tests and 50 previously verified tests, with all 124 passing.

### Integration Verification

- 54/54 Phase 8B live API, CSV and RBAC assertions passed.
- 13/13 runtime components reported healthy.
- 8/8 Eureka applications registered.
- Frontend production build passed.
- MySQL covering indexes verified using EXPLAIN.
- Playwright Chromium verification passed.
- Zero reported browser console errors.
- Zero reported page errors.
- Responsive layouts verified at desktop, tablet and mobile widths.

### Performance Improvements

Route-based code splitting reduced the main frontend JavaScript bundle from approximately 542.43 kB to 354.60 kB during Phase 8A.

Advanced analytics charts are lazy-loaded to reduce unnecessary initial JavaScript loading.

---

## Project Structure

```text
LearnSphere-LMS/
├── auth-service/
├── user-service/
├── course-service/
├── enrollment-service/
├── content-service/
├── assessment-service/
├── certificate-service/
├── discovery-server/
├── api-gateway/
├── frontend/
├── infrastructure/
├── docs/
│   ├── screenshots/
│   ├── UI_GUIDE.md
│   ├── FRONTEND_ARCHITECTURE.md
│   ├── ANALYTICS_GUIDE.md
│   ├── ANALYTICS_METRICS.md
│   └── ANALYTICS_TEST_REPORT.md
├── pom.xml
├── README.md
└── .gitignore
```

---

## Documentation

The project includes documentation covering:

- System architecture.
- Project implementation plan.
- Database design.
- API contracts.
- Implementation status.
- User interface guide.
- Frontend architecture.
- Analytics architecture.
- Metric definitions.
- Analytics test results.
- Application screenshots.

Refer to the `docs/` directory and root-level documentation for implementation details.

---

## Development Roadmap

- [x] Phase 0 — Project planning and architecture.
- [x] Phase 1 — Microservices infrastructure.
- [x] Phase 2 — Authentication and user management.
- [x] Phase 3 — Course management.
- [x] Phase 4 — Enrollment and feedback.
- [x] Phase 5 — Learning materials and video streaming.
- [x] Phase 6 — Assignments, quizzes and course completion.
- [x] Phase 7 — PDF certificates and QR verification.
- [x] Phase 8A — Professional UI/UX enhancement.
- [x] Phase 8B — Advanced analytics and reporting.
- [ ] Phase 9A — Final microservices integration.
- [ ] Phase 9B — Security and performance hardening.
- [ ] Phase 9C — Complete case study demonstration.
- [ ] Phase 10 — Final project delivery.

---

## Current Project Status

LearnSphere is functionally implemented and locally verified through Phase 8B.

The platform supports the complete learning lifecycle, from user registration and course enrollment to assessment evaluation, course completion, certificate issuance and analytics.

Final production hardening, comprehensive integration verification and deployment preparation remain planned.

### Known Limitations

- The current development environment uses native Windows infrastructure.
- Some sample MP4 codecs may require browser-compatible re-encoding.
- Mailpit is used for local email testing rather than production email delivery.
- Production deployment requires TLS, secure cookie configuration and production secret management.
- Final Phase 9 security and performance testing is pending.

---

## Learning Outcomes

This project demonstrates practical implementation of:

- Java full-stack development.
- Distributed microservices architecture.
- REST API development.
- Spring Security and JWT authentication.
- Relational database design.
- Database-per-service architecture.
- Distributed data synchronization.
- Secure object storage.
- Multimedia streaming.
- Automated assessment evaluation.
- PDF and QR code generation.
- Interactive data analytics.
- Automated integration testing.
- Responsive frontend development.
- Native infrastructure automation.

---

## Author

**Bhuvaneswari*

Java Full Stack Developer | Software Engineering Enthusiast


---

**LearnSphere LMS — Learn. Assess. Achieve.**
