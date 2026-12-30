package com.wtn.openapi;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/students")
@Tag(name = "Students", description = "CRUD operations for Student Management")
public class StudentController {

    private final Map<Long, Student> store = new ConcurrentHashMap<>();

    public StudentController() {
        store.put(101L, new Student(101L, "Ananya", "CSE", "ananya@example.com", 91));
    }

    @GetMapping
    @Operation(summary = "Get all students", description = "Returns the complete list of registered students")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved student list")
    public List<Student> getAll() {
        return new ArrayList<>(store.values());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get student by ID", description = "Fetches a single student record by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Student found"),
            @ApiResponse(responseCode = "404", description = "Student not found")
    })
    public ResponseEntity<Student> getById(
            @Parameter(description = "ID of the student to retrieve", example = "101")
            @PathVariable Long id) {
        Student s = store.get(id);
        return s != null ? ResponseEntity.ok(s) : ResponseEntity.notFound().build();
    }

    @PostMapping
    @Operation(summary = "Create a new student", description = "Registers a new student record")
    @ApiResponse(responseCode = "201", description = "Student created successfully")
    public ResponseEntity<Student> create(@RequestBody Student student) {
        store.put(student.getStudentId(), student);
        return ResponseEntity.status(HttpStatus.CREATED).body(student);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a student", description = "Updates an existing student record")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Student updated"),
            @ApiResponse(responseCode = "404", description = "Student not found")
    })
    public ResponseEntity<Student> update(
            @Parameter(description = "ID of the student to update") @PathVariable Long id,
            @RequestBody Student student) {
        if (!store.containsKey(id)) {
            return ResponseEntity.notFound().build();
        }
        student.setStudentId(id);
        store.put(id, student);
        return ResponseEntity.ok(student);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a student", description = "Deletes a student record by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Student deleted"),
            @ApiResponse(responseCode = "404", description = "Student not found")
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "ID of the student to delete") @PathVariable Long id) {
        return store.remove(id) != null ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
