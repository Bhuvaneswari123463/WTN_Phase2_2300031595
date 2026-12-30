# Exercise 27: Nested Components and Component Communication

## Objective
Pass data from parent to child using `@Input()` and emit events from child to parent using `@Output()` and `EventEmitter`.

## Problem Statement
Create `ParentComponent` and reusable `StudentCardComponent` displaying multiple student cards and emitting selected student info back to parent.

## Implementation Approach
- Implemented `StudentCardComponent` (`@Input() student`, `@Output() selected`) and `ParentComponent` in `src/main.ts`.

## Steps to Execute
```powershell
npm install
npm run build
npm start
```

## Sample Input
Click `Select Student` on any `StudentCardComponent`.

## Verified Output
- `npm run build` (`ng build`) succeeded cleanly.
