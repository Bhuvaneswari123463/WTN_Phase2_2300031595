package com.wtn.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * Spring Data JPA repository providing built-in CRUD and custom finder methods.
 */
public interface StudentRepository extends JpaRepository<Student, Long> {

    // Custom derived query methods required by Exercise 2
    List<Student> findByDepartment(String department);

    List<Student> findByStudentName(String studentName);

    List<Student> findByMarksGreaterThan(Integer marks);
}
