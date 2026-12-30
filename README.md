# WTN Phase 2 — Lab Practice Exercises

## Overview
Complete, verified implementation of all **32 Wipro TalentNext (WTN) Phase 2 Hands-On Lab Practice Exercises** covering Backend (Spring Boot, Spring Data JPA, Microservices, Netflix Eureka, Spring Cloud Gateway, Resilience4J, Apache Kafka, OpenAPI, JUnit/Mockito), Frontend (React JS, TypeScript, Angular 20, Angular Material), and Node.js.

- **Student Name:** `[YOUR_NAME]`
- **Roll Number:** `[YOUR_ROLL_NUMBER]`
- **Repository:** `WTN_Phase2_[YOUR_ROLL_NUMBER]`

> **Note:** The Capstone Project is excluded from this repository and will be maintained separately.

## Technologies Used
- **Backend:** Java 21, Spring Boot 3.4.5, Spring Web, Spring Data JPA, Jakarta Bean Validation, H2, MySQL 8, Springdoc OpenAPI 2.8.8, Spring Cloud 2024.0.1 (Eureka, Gateway, OpenFeign, LoadBalancer, Resilience4J), Apache Kafka, JUnit 5, Mockito, MockMvc
- **Frontend:** React 19, Vite 7, React Router 7, TypeScript 5.9, Angular 20, Angular Material 20, RxJS
- **Runtime & Tools:** Node.js 22+, npm 10+, Apache Maven 3.9+, Postman, Docker Compose (optional for MySQL/Kafka)

## Repository Structure
```text
WTN_Phase2_[YOUR_ROLL_NUMBER]/
├── Lab_Practice_Exercises/
│   ├── Exercise_01/ ... Exercise_32/
│   ├── README.md
│   └── TEST_REPORT.md
├── .gitignore
└── README.md
```

## Prerequisites
- **JDK 21** and **Apache Maven 3.9+**
- **Node.js 22+** and **npm 10+**
- *(Optional)* **MySQL 8** and **Apache Kafka** (or Docker Desktop) for external DB/broker labs — all backend labs default to H2 in-memory for zero-config execution.

## Execution Instructions
- **Backend Exercises (`Exercise_01` – `Exercise_12`):**
  ```powershell
  cd Lab_Practice_Exercises/Exercise_01
  mvn test
  mvn spring-boot:run
  ```
- **React Exercises (`Exercise_14` – `Exercise_22`):**
  ```powershell
  cd Lab_Practice_Exercises/Exercise_14
  npm install
  npm run build
  npm run dev
  ```
- **TypeScript (`Exercise_23`) & Node.js (`Exercise_21/nodejs-labs`):**
  ```powershell
  cd Lab_Practice_Exercises/Exercise_23
  npm install && npm test
  ```
- **Angular Exercises (`Exercise_24` – `Exercise_32`):**
  ```powershell
  cd Lab_Practice_Exercises/Exercise_24
  npm install
  npm run build
  npm start
  ```

## Testing Summary
- All 32 exercises are documented and organized into individual folders.
- All Java/Maven backend exercises (`Exercise_01` – `Exercise_12`) compiled and passed JUnit/Mockito/MockMvc tests.
- All React (`Exercise_14` – `Exercise_22`), Node.js (`Exercise_21`), TypeScript (`Exercise_23`), and Angular (`Exercise_24` – `Exercise_32`) exercises built and passed their automated checks.
- Detailed per-exercise verification logs are recorded in [Lab_Practice_Exercises/TEST_REPORT.md](Lab_Practice_Exercises/TEST_REPORT.md).
