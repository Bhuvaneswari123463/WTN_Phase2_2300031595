# Exercise 25: Angular Components and Data Binding

## Objective
Demonstrate Angular interpolation, property binding, event binding, and two-way data binding (`ngModel`) in a Student Profile page.

## Problem Statement
Create `StudentComponent` implementing `{{ }}`, `[disabled]`, `(click)`, and `[(ngModel)]`.

## Implementation Approach
- Imported `FormsModule` in `StudentComponent` (`src/main.ts`) to support two-way binding alongside interpolation, property binding, and event binding.

## Steps to Execute
```powershell
npm install
npm run build
npm start
```

## Sample Input
Edit `studentName` or `department` via `[(ngModel)]` or click `Bonus +1 Mark`.

## Verified Output
- `npm run build` (`ng build`) succeeded cleanly.
