# Exercise 07: Introduction to Microservices

## Objective
Develop a monolithic Student Management application with 4 modules, analyze module dependencies, diagram the architecture, and compare Monolithic vs Microservices architectures.

## Problem Statement
Include Student, Course, Marks, and Department modules in a single monolith, document inter-module dependencies, and contrast monolith vs microservices.

## Implementation Approach
- Implemented `com.wtn.monolith` with `student`, `course`, `marks`, and `department` packages and `MonolithController`.
- Documented architecture diagram (Mermaid), module dependencies, and comparison table in `architecture.md`.

## Steps to Execute
```powershell
mvn test
```

## Sample Input
- `POST /api/departments`, `POST /api/students`, `POST /api/courses`, `POST /api/marks`

## Verified Output
- `mvn test`: `Tests run: 1, Failures: 0, Errors: 0` (`MonolithControllerTest` passed).
