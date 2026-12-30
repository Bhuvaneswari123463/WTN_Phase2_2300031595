# Exercise 22: ReactJS Evaluation and Backend Integration

## Objective
Connect a React Student Management frontend to Spring Boot REST APIs using `fetch` with CRUD operations, search, loading states, and error handling.

## Problem Statement
Implement Student Registration, List, Update, Delete, Search, loading/error indicators, and backend REST API integration.

## Implementation Approach
- `src/api.js` integrates with `http://localhost:8080/students` via `fetch`, with graceful offline demo fallback in `src/App.jsx`.

## Steps to Execute
```powershell
npm install
npm run build
npm test
```

## Sample Input
Register/update/delete student records via the form or search by name/department.

## Verified Output
- `npm run build` and `npm test` (`src/api.test.js`) passed.
