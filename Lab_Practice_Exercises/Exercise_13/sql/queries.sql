-- After starting the backend with the mysql profile and creating students via REST:
USE studentdb;
SELECT student_id, student_name, department, email, marks FROM students ORDER BY student_name;
SELECT student_id, student_name, marks FROM students WHERE department='CSE' AND marks >= 80 ORDER BY marks DESC;
SELECT department, COUNT(*) AS count_students, AVG(marks) AS average_marks FROM students GROUP BY department;
SELECT student_id, student_name, marks FROM students ORDER BY marks DESC LIMIT 5 OFFSET 0;
-- For the monolith relationship exercise:
SELECT s.student_name, c.name AS course FROM students s JOIN student_courses sc ON s.student_id=sc.student_id JOIN courses c ON sc.course_id=c.id;
