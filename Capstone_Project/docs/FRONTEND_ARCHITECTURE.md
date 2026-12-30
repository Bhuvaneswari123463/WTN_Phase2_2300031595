# LearnSphere LMS — Frontend Architecture

## Stack
- **React 19** + **TypeScript 5.8** + **Vite 6** + **Tailwind CSS v4** + **React Router 7** + **Axios 1.9** + **Lucide Icons**

## Security & Session Design
- **In-memory JWT access tokens** (`httpClient.ts`) — never persisted in `localStorage` or `sessionStorage`.
- **`HttpOnly` refresh token cookie** with single-flight Axios refresh retry + `X-CSRF-Token` header (`ls_csrf` cookie).
- **Relative API base URL:** `baseURL: '/api'` (proxied by Vite to API Gateway `http://localhost:8080`). All API client modules (`authApi`, `userApi`, `courseApi`, `enrollmentApi`, `contentApi`, `assessmentApi`, `certificateApi`) pass paths relative to `/api` (e.g., `/courses`, `/assessments/...`, `/certificates/...`).
- **Route guards:** `GuestRoute`, `ProtectedRoute`, `RoleRoute` (`STUDENT`, `INSTRUCTOR`, `ADMIN`).

## Performance Optimization (Phase 8A)
- **Route-based code splitting** via `React.lazy` + `Suspense` in `src/App.tsx`.
- **Measured bundle improvement (`vite build`):**
  - Before Phase 8A: single JS chunk **`542.43 kB`** (`148.02 kB` gzip).
  - After Phase 8A: main chunk **`354.60 kB`** (`115.84 kB` gzip) — **`-34.6%` raw / `-21.7%` gzip**, with lazy route chunks (`4–12 kB` each; `CourseEditorPage` `41.56 kB`).
- **Debounced catalog search** (300 ms) synced cleanly to URL query parameters (`?q=&categoryId=&difficulty=`).
- **Native lazy-loaded images** (`loading="lazy"`) on course cards.

## Route Map
- Public: `/`, `/courses`, `/courses/:idOrSlug`, `/instructors/:id`, `/verify`, `/verify/:identifier`
- Guest auth: `/login`, `/register`, `/register/student`, `/register/instructor`, `/forgot-password`, `/reset-password`
- Shared protected: `/profile`, `/account/security`
- Student: `/student/dashboard`, `/student/my-learning`, `/student/certificates`, `/learn/:courseId`, `/learn/:courseId/assessments`, `/courses/:courseId/quizzes/:quizId/attempt`
- Instructor: `/instructor/dashboard`, `/instructor/courses`, `/instructor/courses/new`, `/instructor/courses/:courseId/edit`, `/instructor/students`, `/instructor/feedback`
- Admin: `/admin/dashboard`, `/admin/users`, `/admin/courses`, `/admin/enrollments`, `/admin/certificates`
