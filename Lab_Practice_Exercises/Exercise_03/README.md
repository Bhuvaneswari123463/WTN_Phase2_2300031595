# Exercise 03: Spring Data JPA Advanced Operations

## Objective
Implement pagination, sorting, JPA entity relationships, and custom JPQL queries.

## Problem Statement
Support page-by-page retrieval, sorting by name and marks, department filtering, One-to-One (`Student`–`Address`), One-to-Many (`Department`–`Students`), Many-to-Many (`Students`–`Courses`), and custom `@Query` JPQL methods.

## Implementation Approach
- Modeled `Address`, `Department`, `Course`, and `Student` entities with `@OneToOne`, `@OneToMany`, `@ManyToOne`, and `@ManyToMany`.
- Added `Pageable` + `Sort` endpoints in `StudentController` and `@Query` JPQL queries in `StudentRepository`.

## Steps to Execute
```powershell
mvn test
```

## Sample Input
- `GET /students/page?page=0&size=2&sortBy=studentName&direction=asc`
- `GET /students/achievers?department=CSE&minMarks=90`

## Verified Output
- `mvn test`: `Tests run: 1, Failures: 0, Errors: 0` (`JpaAdvancedTest` verified sorting, pagination, relationships, and JPQL).
