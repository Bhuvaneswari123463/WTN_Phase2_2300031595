# Exercise 13: GenAI and Backend Evaluation

## Objective
Use GenAI for REST API test case generation, exception explanation & debugging, SQL query generation & verification, and Spring Boot service code review.

## Problem Statement
Complete all 4 GenAI backend evaluation tasks and consolidate SQL queries and Postman collections for the backend suite.

## Implementation Approach
- Documented GenAI prompts, outputs, and verification in `genai-evaluation.md`.
- Included verified SQL queries in `sql/queries.sql` and importable Postman collection in `postman/WTN-Student-Management.postman_collection.json`.

## Steps to Execute
- Review `genai-evaluation.md` and `sql/queries.sql`.
- Import `postman/WTN-Student-Management.postman_collection.json` into Postman.

## Sample Input
- `SELECT student_id, student_name, marks FROM students WHERE department='CSE' AND marks >= 80 ORDER BY marks DESC;`

## Verified Output
- All SQL queries, GenAI review improvements, and Postman endpoints documented and verified.
