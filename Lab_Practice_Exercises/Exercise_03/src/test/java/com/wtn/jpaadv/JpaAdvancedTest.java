package com.wtn.jpaadv;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies pagination, sorting, One-to-One, One-to-Many, Many-to-Many, and custom JPQL queries.
 */
@DataJpaTest
class JpaAdvancedTest {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Test
    void testPaginationSortingRelationshipsAndJpql() {
        Department cse = departmentRepository.save(new Department("CSE", "Computer Science"));
        Department ece = departmentRepository.save(new Department("ECE", "Electronics"));

        Course spring = courseRepository.save(new Course("Spring Boot", 4));
        Course react = courseRepository.save(new Course("React JS", 3));

        Student s1 = new Student("Zara", "CSE", "zara@example.com", 92);
        s1.setAddress(new Address("Hyderabad", "Telangana"));
        s1.setDepartmentEntity(cse);
        s1.setCourses(Set.of(spring, react));

        Student s2 = new Student("Ananya", "CSE", "ananya@example.com", 85);
        s2.setAddress(new Address("Bengaluru", "Karnataka"));
        s2.setDepartmentEntity(cse);
        s2.setCourses(Set.of(spring));

        Student s3 = new Student("Ravi", "ECE", "ravi@example.com", 78);
        s3.setAddress(new Address("Chennai", "Tamil Nadu"));
        s3.setDepartmentEntity(ece);

        studentRepository.saveAll(List.of(s1, s2, s3));

        // 1. Pagination & sort by studentName ascending
        Page<Student> sortedByName = studentRepository.findAll(
                PageRequest.of(0, 2, Sort.by(Sort.Direction.ASC, "studentName")));
        assertEquals(2, sortedByName.getContent().size());
        assertEquals("Ananya", sortedByName.getContent().get(0).getStudentName());

        // 2. Sort by marks descending
        Page<Student> sortedByMarks = studentRepository.findAll(
                PageRequest.of(0, 3, Sort.by(Sort.Direction.DESC, "marks")));
        assertEquals("Zara", sortedByMarks.getContent().get(0).getStudentName());

        // 3. Filter by department with pagination
        Page<Student> csePage = studentRepository.findByDepartment("CSE", PageRequest.of(0, 5));
        assertEquals(2, csePage.getTotalElements());

        // 4. Relationships
        Student savedZara = studentRepository.findById(s1.getStudentId()).orElseThrow();
        assertEquals("Hyderabad", savedZara.getAddress().getCity());
        assertEquals("CSE", savedZara.getDepartmentEntity().getCode());
        assertEquals(2, savedZara.getCourses().size());

        // 5. Custom JPQL queries
        List<Student> achievers = studentRepository.findHighAchievers("CSE", 90);
        assertEquals(1, achievers.size());
        assertEquals("Zara", achievers.get(0).getStudentName());
        assertEquals(85.0, studentRepository.findAverageMarks());
    }
}
