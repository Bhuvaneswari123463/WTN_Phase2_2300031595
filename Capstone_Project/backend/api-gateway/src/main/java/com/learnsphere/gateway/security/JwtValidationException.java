package com.learnsphere.gateway.security;

public class JwtValidationException extends RuntimeException {

    private final String errorCode;

    public JwtValidationException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public JwtValidationException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
