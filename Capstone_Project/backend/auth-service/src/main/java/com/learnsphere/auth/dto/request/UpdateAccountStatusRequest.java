package com.learnsphere.auth.dto.request;

import com.learnsphere.auth.entity.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateAccountStatusRequest(
        @NotNull(message = "Account status is required")
        AccountStatus status
) {
}
