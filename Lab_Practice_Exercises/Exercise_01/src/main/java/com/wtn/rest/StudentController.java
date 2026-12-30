package com.wtn.rest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * REST Controller exposing CRUD endpoints for Student Management.
 */
@RestController
@RequestMapping("/students")
public class StudentController {

    // In-memory thread-safe store for REST Fundamentals lab
    private final Map<Long, Student> store = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(100);

    public StudentController() {
        // Seed initial sample records
        Student s1 = new Student(101L, "Ananya", "CSE", "ananya@example.com", 91);
        Student s2 = new Student(102L, "Ravi", "ECE", "ravi@example.com", 84);
        store.put(s1.getStudentId(), s1);
        store.put(s2.getStudentId(), s2);
        idSequence.set(102);
    }

    /**
     * GET /students - Retrieve all students.
     */
    @GetMapping
    public List<Student> getAllStudents() {
        return new ArrayList<>(store.values());
    }

    /**
     * GET /students/{id} - Retrieve a single student by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Student> getStudentById(@PathVariable Long id) {
        Student student = store.get(id);
        if (student == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(student);
    }

    /**
     * POST /students - Create a new student record.
     */
    @PostMapping
    public ResponseEntity<Student> createStudent(@RequestBody Student student) {
        Long id = student.getStudentId() != null ? student.getStudentId() : idSequence.incrementAndGet();
        student.setStudentId(id);
        store.put(id, student);
        return ResponseEntity.status(HttpStatus.CREATED).body(student);
    }

    /**
     * PUT /students/{id} - Update an existing student record.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Student> updateStudent(@PathVariable Long id, @RequestBody Student updated) {
        if (!store.containsKey(id)) {
            return ResponseEntity.notFound().build();
        }
        updated.setStudentId(id);
        store.put(id, updated);
        return ResponseEntity.ok(updated);
    }

    /**
     * DELETE /students/{id} - Delete a student record.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {
        if (store.remove(id) == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
