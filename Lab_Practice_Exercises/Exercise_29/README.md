# Exercise 29: Angular Services and Dependency Injection

## Objective
Encapsulate student CRUD state in an injectable `StudentService` and inject it into `StudentComponent`.

## Problem Statement
Implement `getStudents()`, `getStudentById()`, `addStudent()`, `updateStudent()`, and `deleteStudent()` in `StudentService`.

## Implementation Approach
- Created `src/app/student.service.ts` (`@Injectable({ providedIn: 'root' })`) and injected it via `inject(StudentService)` in `StudentComponent`.

## Steps to Execute
```powershell
npm install
npm run build
npm start
```

## Sample Input
Add or delete student records via the UI.

## Verified Output
- `npm run build` (`ng build`) succeeded cleanly.
