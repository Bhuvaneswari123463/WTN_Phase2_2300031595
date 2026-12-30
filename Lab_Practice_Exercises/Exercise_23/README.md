# Exercise 23: TypeScript Fundamentals

## Objective
Practice TypeScript fundamentals: variables, data types, arrays, functions, loops, conditions, classes, inheritance, interfaces, and object collections.

## Problem Statement
Implement `basics.ts` (types, arrays, functions, loops, conditions) and `student.ts` (`Identifiable` interface, `Student` class, `GraduateStudent` inheritance, array of students).

## Implementation Approach
- Configured `tsconfig.json` (`strict: true`, `noImplicitOverride: true`, target `ES2022`).

## Steps to Execute
```powershell
npm install
npm test
```

## Sample Input
`[91, 84, 95, 76, 32]` and 3 `Student`/`GraduateStudent` instances.

## Verified Output
- `tsc` compiled cleanly and `node dist/basics.js && node dist/student.js` printed grades, PASS/FAIL statuses, and thesis details.
