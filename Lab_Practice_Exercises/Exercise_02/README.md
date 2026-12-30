# Exercise 02: Spring Data JPA and Database Connectivity

## Objective
Connect Spring Boot to a relational database (`studentdb`) using Spring Data JPA and implement built-in and custom repository finder methods.

## Problem Statement
Create `Student` entity, `StudentRepository extends JpaRepository<Student, Long>`, implement `save()`, `findAll()`, `findById()`, `deleteById()`, and custom methods `findByDepartment()`, `findByStudentName()`, and `findByMarksGreaterThan()`.

## Implementation Approach
- Configured H2 (`studentdb`) by default for zero-config execution and `application-mysql.properties` + `sql/init.sql` for MySQL 8.
- Verified all CRUD operations and custom derived queries using `@DataJpaTest` in `StudentRepositoryTest`.

## Steps to Execute
```powershell
mvn test
# Optional MySQL profile:
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

## Sample Input
- `new Student("Ananya", "CSE", "ananya@example.com", 91)`
- `new Student("Ravi", "ECE", "ravi@example.com", 72)`

## Verified Output
- `mvn test`: `Tests run: 1, Failures: 0, Errors: 0` — Hibernate DDL & SQL queries executed and verified.
