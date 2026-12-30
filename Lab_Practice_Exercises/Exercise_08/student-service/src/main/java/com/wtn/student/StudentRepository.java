package com.wtn.student;
import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import org.springframework.data.domain.*; import java.util.*;
public interface StudentRepository extends JpaRepository<Student,Long> {
 List<Student> findByDepartment(String department); Page<Student> findByDepartment(String department,Pageable page);
 List<Student> findByStudentName(String studentName); List<Student> findByMarksGreaterThan(Integer marks);
 List<Student> findByStudentNameContainingIgnoreCase(String name);
 Optional<Student> findByEmail(String email);
 @Query("select coalesce(max(s.studentId),0) from Student s") long maxId();
 @Query("select s from Student s where s.department=:dept and s.marks>=:minimum order by s.marks desc") List<Student> highAchievers(@Param("dept") String dept,@Param("minimum") int minimum);
}
