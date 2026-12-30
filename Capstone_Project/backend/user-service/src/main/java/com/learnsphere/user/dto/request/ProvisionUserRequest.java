package com.learnsphere.user.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProvisionUserRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Size(max = 32) String role,
        @NotBlank @Size(max = 32) String accountStatus,
        boolean instructorApproved,
        @Size(max = 32) String approvalStatus,
        @Size(max = 500) String reviewNote
) {
    public ProvisionUserRequest(
            String email, String fullName, String role, String accountStatus, boolean instructorApproved) {
        this(email, fullName, role, accountStatus, instructorApproved, null, null);
    }
}
