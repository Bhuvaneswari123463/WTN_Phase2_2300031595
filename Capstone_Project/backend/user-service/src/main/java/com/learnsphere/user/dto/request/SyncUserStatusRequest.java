package com.learnsphere.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SyncUserStatusRequest(
        @NotBlank @Size(max = 32) String accountStatus,
        boolean instructorApproved,
        @Size(max = 32) String approvalStatus,
        @Size(max = 500) String reviewNote
) {
    public SyncUserStatusRequest(String accountStatus, boolean instructorApproved) {
        this(accountStatus, instructorApproved, null, null);
    }
}
