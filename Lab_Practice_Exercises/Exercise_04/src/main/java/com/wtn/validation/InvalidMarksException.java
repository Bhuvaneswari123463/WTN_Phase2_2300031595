package com.wtn.validation;

/**
 * Thrown when marks fall outside the valid 0-100 range.
 */
public class InvalidMarksException extends RuntimeException {
    public InvalidMarksException(String message) {
        super(message);
    }
}
