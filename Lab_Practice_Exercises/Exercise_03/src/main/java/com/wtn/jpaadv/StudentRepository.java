package com.wtn.jpaadv;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repository supporting pagination, sorting, department filtering, and custom JPQL queries.
 */
public interface StudentRepository extends JpaRepository<Student, Long> {

    Page<Student> findByDepartment(String department, Pageable pageable);

    // Custom JPQL query: high achievers in a given department
    @Query("SELECT s FROM Student s WHERE s.department = :dept AND s.marks >= :minMarks ORDER BY s.marks DESC")
    List<Student> findHighAchievers(@Param("dept") String department, @Param("minMarks") int minMarks);

    // Custom JPQL query: average marks across all students
    @Query("SELECT AVG(s.marks) FROM Student s")
    Double findAverageMarks();
}
