package com.wtn.monolith;

import com.wtn.monolith.course.Course;
import com.wtn.monolith.department.Department;
import com.wtn.monolith.marks.Mark;
import com.wtn.monolith.student.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

interface StudentRepo extends JpaRepository<Student, Long> {}
interface CourseRepo extends JpaRepository<Course, Long> {}
interface MarkRepo extends JpaRepository<Mark, Long> {}
interface DepartmentRepo extends JpaRepository<Department, String> {}

/**
 * Single controller exposing Student, Course, Marks, and Department modules inside the monolith.
 */
@RestController
@RequestMapping("/api")
public class MonolithController {

    private final StudentRepo students;
    private final CourseRepo courses;
    private final MarkRepo marks;
    private final DepartmentRepo departments;

    public MonolithController(StudentRepo students, CourseRepo courses, MarkRepo marks, DepartmentRepo departments) {
        this.students = students;
        this.courses = courses;
        this.marks = marks;
        this.departments = departments;
    }

    @GetMapping("/students") public List<Student> listStudents() { return students.findAll(); }
    @PostMapping("/students") public Student addStudent(@RequestBody Student s) { return students.save(s); }

    @GetMapping("/courses") public List<Course> listCourses() { return courses.findAll(); }
    @PostMapping("/courses") public Course addCourse(@RequestBody Course c) { return courses.save(c); }

    @GetMapping("/marks") public List<Mark> listMarks() { return marks.findAll(); }
    @PostMapping("/marks") public Mark addMark(@RequestBody Mark m) { return marks.save(m); }

    @GetMapping("/departments") public List<Department> listDepartments() { return departments.findAll(); }
    @PostMapping("/departments") public Department addDepartment(@RequestBody Department d) { return departments.save(d); }
}
