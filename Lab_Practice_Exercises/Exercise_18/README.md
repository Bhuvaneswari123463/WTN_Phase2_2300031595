# Exercise 18: Composable Components and Form Handling

## Objective
Build a reusable Student Registration Form demonstrating controlled and uncontrolled components, field validation, and displaying submitted details.

## Problem Statement
Include Student Name, Roll Number, Email, Department, and Gender; validate required fields, valid email, and roll number format; display submitted details.

## Implementation Approach
- Implemented `ControlledRegistrationForm`, `UncontrolledQuickNote`, and pure validation logic in `src/validation.js` tested with `src/validation.test.js`.

## Steps to Execute
```powershell
npm install
npm run build
npm test
```

## Sample Input
`{ studentName: 'Ananya', rollNumber: '2200031595', email: 'ananya@example.com', department: 'CSE', gender: 'Female' }`

## Verified Output
- `npm run build` and `npm test` passed.
