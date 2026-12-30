package com.wtn.validation;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/students")
public class StudentController {

    private final Map<Long, Student> store = new ConcurrentHashMap<>();
    private final AtomicLong idSeq = new AtomicLong(1);

    @GetMapping("/{id}")
    public Student getById(@PathVariable Long id) {
        Student student = store.get(id);
        if (student == null) {
            throw new StudentNotFoundException("Student " + id + " not found");
        }
        return student;
    }

    @PostMapping
    public ResponseEntity<Student> create(@Valid @RequestBody Student student) {
        if (student.getMarks() < 0 || student.getMarks() > 100) {
            throw new InvalidMarksException("Marks must be between 0 and 100");
        }
        boolean emailExists = store.values().stream()
                .anyMatch(s -> s.getEmail().equalsIgnoreCase(student.getEmail()));
        if (emailExists) {
            throw new DuplicateStudentException("Email already exists: " + student.getEmail());
        }
        Long id = student.getStudentId() != null ? student.getStudentId() : idSeq.getAndIncrement();
        if (store.containsKey(id)) {
            throw new DuplicateStudentException("Student ID already exists: " + id);
        }
        student.setStudentId(id);
        store.put(id, student);
        return ResponseEntity.status(HttpStatus.CREATED).body(student);
    }

    @GetMapping
    public List<Student> list() {
        return new ArrayList<>(store.values());
    }
}
