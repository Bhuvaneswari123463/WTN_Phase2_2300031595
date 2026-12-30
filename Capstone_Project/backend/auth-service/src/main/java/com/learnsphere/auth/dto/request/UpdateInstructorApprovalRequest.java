package com.learnsphere.auth.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateInstructorApprovalRequest(
        Boolean approved,
        @Size(max = 32) String approvalStatus,
        @Size(max = 500) String reviewNote
) {
    public UpdateInstructorApprovalRequest(boolean approved) {
        this(approved, approved ? "APPROVED" : "PENDING", null);
    }
}
