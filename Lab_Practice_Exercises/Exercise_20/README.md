# Exercise 20: Context API and React Router

## Objective
Implement multi-page navigation with React Router, global authentication state with Context API, and protected routes for the Student Dashboard.

## Problem Statement
Create `Home`, `Student`, `Courses`, `About`, `AuthContext`, and a protected `StudentDashboard` route.

## Implementation Approach
- Created `src/AuthContext.jsx` and `ProtectedRoute` wrapper using `react-router-dom` v7.

## Steps to Execute
```powershell
npm install
npm run build
npm run dev
```

## Sample Input
Navigate to `/dashboard` -> redirects to `/login` until signed in via `AuthContext`.

## Verified Output
- `npm run build` succeeded cleanly.
