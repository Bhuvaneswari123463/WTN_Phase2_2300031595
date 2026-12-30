package com.learnsphere.auth.service;

public interface PasswordResetEmailService {

    void sendPasswordResetEmail(String recipientEmail, String fullName, String rawResetToken);
}
