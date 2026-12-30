-- Create database studentdb for Exercise 02
CREATE DATABASE IF NOT EXISTS studentdb CHARACTER SET utf8mb4;
USE studentdb;

-- Verify records in MySQL
SELECT student_id, student_name, department, email, marks FROM students;
