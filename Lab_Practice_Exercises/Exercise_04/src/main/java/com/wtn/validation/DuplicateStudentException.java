package com.wtn.validation;

/**
 * Thrown when attempting to register a student with a duplicate ID or email.
 */
public class DuplicateStudentException extends RuntimeException {
    public DuplicateStudentException(String message) {
        super(message);
    }
}
