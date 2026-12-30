# LearnSphere LMS — UI & Design System Guide

## Visual Language
- **Primary:** Indigo (`indigo-600` / `indigo-700`, focus rings `indigo-100`).
- **Neutral:** Slate (`slate-50` page background, `white` elevated cards, `slate-200` borders, `slate-900` headings, `slate-600` body).
- **Semantic Status:** Emerald (`emerald-50`/`emerald-700` for published/active/completed/passed/issued), Amber (`amber-50`/`amber-800` for draft/pending/submitted), Rose (`rose-50`/`rose-700` for revoked/failed/deactivated/archived).
- **Typography:** `Inter` via Google Fonts with system sans fallbacks and `.tabular-nums` for KPI counters, scores, timers, and percentages.
- **Icons:** `lucide-react` (tree-shaken, accessible `aria-hidden` icons).

## Reusable Component Inventory (`frontend/src/components/`)
- **`PublicNavbar.tsx`** — Sticky responsive navigation bar with LearnSphere brand mark, `Home`, `Courses`, `Verify Certificate`, auth CTAs (or Dashboard shortcut when signed in), and mobile hamburger drawer.
- **`SiteFooter.tsx`** — Clean 4-column footer linking only to real implemented routes (zero fabricated metrics).
- **`DashboardShell.tsx`** — Responsive SaaS workspace layout with fixed desktop left sidebar (`w-64`), slide-out mobile drawer, role-specific navigation (`STUDENT`, `INSTRUCTOR`, `ADMIN`), user profile card, and sign-out button.
- **`CourseCard.tsx`** — Reusable catalog/homepage card showing real thumbnail, difficulty badge, category name, real rating + count (only when rated), instructor name, description, section count, and duration.
- **`ui/Primitives.tsx`** — `StatCard`, `StatusBadge`, `ProgressBar`, `EmptyState`, `ErrorState`, `SkeletonCard`, `LoadingSpinner`.
- **`ui/ToastProvider.tsx`** — Global accessible live-region toast notifications (`useToast()`).
- **`ui/ConfirmDialog.tsx`** — Accessible modal confirmation dialog (`role="dialog"`, `aria-modal="true"`).

## Screenshots (`docs/screenshots/`)
Captured via headless Chromium Playwright against live backend services:
- `01_homepage_desktop.png` (1440×900)
- `02_homepage_mobile.png` (390×844)
- `03_course_catalog.png`
- `04_course_detail.png`
- `05_public_verify.png`
- `06_student_dashboard.png`
- `07_learning_workspace.png`
- `08_student_certificates.png`
- `09_instructor_dashboard.png`
- `10_admin_dashboard.png`
