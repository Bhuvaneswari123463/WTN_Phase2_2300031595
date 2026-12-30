package com.learnsphere.user.dto.response;

import com.learnsphere.user.entity.ApprovalStatus;

public record UserValidationResponse(
        boolean valid,
        String userId,
        String fullName,
        String role,
        String accountStatus,
        boolean instructorApproved,
        ApprovalStatus approvalStatus
) {
}
