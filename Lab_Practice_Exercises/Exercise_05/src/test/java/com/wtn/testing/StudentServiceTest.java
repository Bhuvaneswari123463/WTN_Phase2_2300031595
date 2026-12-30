package com.wtn.testing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for StudentService using JUnit 5 and Mockito (@Mock, @InjectMocks, when/thenReturn, verify).
 */
@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository repository;

    @InjectMocks
    private StudentService service;

    @Test
    void testCreateStudent() {
        Student student = new Student(1L, "Ananya", "CSE", "ananya@example.com", 91);
        when(repository.save(student)).thenReturn(student);

        Student saved = service.createStudent(student);
        assertEquals("Ananya", saved.getStudentName());
        verify(repository, times(1)).save(student);
    }

    @Test
    void testRetrieveStudent() {
        Student student = new Student(1L, "Ananya", "CSE", "ananya@example.com", 91);
        when(repository.findById(1L)).thenReturn(Optional.of(student));

        Student found = service.getStudentById(1L);
        assertEquals("CSE", found.getDepartment());
        verify(repository).findById(1L);
    }

    @Test
    void testStudentNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(StudentNotFoundException.class, () -> service.getStudentById(99L));
        verify(repository).findById(99L);
    }

    @Test
    void testDeleteStudent() {
        Student student = new Student(1L, "Ananya", "CSE", "ananya@example.com", 91);
        when(repository.findById(1L)).thenReturn(Optional.of(student));

        service.deleteStudent(1L);
        verify(repository).delete(student);
    }
}
