# Exercise 30: Angular Routing and REST API Integration

## Objective
Configure Angular Router (`/home`, `/students`, `/students/:id`, `/add-student`) and integrate with Spring Boot REST APIs using `HttpClient`.

## Problem Statement
Use `RouterLink`, `RouterOutlet`, dynamic routing, `HttpClient`, loading indicators, and error handling.

## Implementation Approach
- Configured `provideRouter(routes)` and `provideHttpClient()` in `src/main.ts` with offline fallback when backend is not running.

## Steps to Execute
```powershell
npm install
npm run build
npm start
```

## Sample Input
Navigate between `/home`, `/students`, `/students/101`, and `/add-student`.

## Verified Output
- `npm run build` (`ng build`) succeeded cleanly.
