package com.wtn.jpa;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies save(), findAll(), findById(), deleteById(), and custom repository methods.
 */
@DataJpaTest
class StudentRepositoryTest {

    @Autowired
    private StudentRepository repository;

    @Test
    void testCrudAndCustomFinders() {
        Student s1 = repository.save(new Student("Ananya", "CSE", "ananya@example.com", 91));
        Student s2 = repository.save(new Student("Ravi", "ECE", "ravi@example.com", 72));
        Student s3 = repository.save(new Student("Meera", "CSE", "meera@example.com", 88));

        assertEquals(3, repository.findAll().size());
        assertTrue(repository.findById(s1.getStudentId()).isPresent());

        // Custom finders
        List<Student> cseStudents = repository.findByDepartment("CSE");
        assertEquals(2, cseStudents.size());

        List<Student> byName = repository.findByStudentName("Ravi");
        assertEquals(1, byName.size());

        List<Student> highScorers = repository.findByMarksGreaterThan(80);
        assertEquals(2, highScorers.size());

        repository.deleteById(s2.getStudentId());
        assertEquals(2, repository.findAll().size());
    }
}
