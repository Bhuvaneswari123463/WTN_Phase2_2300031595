# Exercise 16: React Props and State

## Objective
Demonstrate React props and `useState` hooks through `StudentCard`, a Counter app, a Marks Calculator, and a Student Search app.

## Problem Statement
Pass Student ID, Name, Department, and Marks via props; build a `useState` counter, a marks calculator (total, average, Pass/Fail), and a student search filter.

## Implementation Approach
- Separated pure calculation and search helpers into `src/logic.js` with Node unit tests in `src/logic.test.js`.

## Steps to Execute
```powershell
npm install
npm run build
npm test
```

## Sample Input
Scores `[80, 90, 85]` -> Total `255`, Average `85`, Status `PASS`.

## Verified Output
- `npm run build` and `npm test` (`node --test`) passed.
