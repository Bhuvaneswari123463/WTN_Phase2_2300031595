package com.learnsphere.auth.mapper;

import com.learnsphere.auth.dto.response.AccountSummaryResponse;
import com.learnsphere.auth.entity.Account;

public final class AccountMapper {

    private AccountMapper() {
    }

    public static AccountSummaryResponse toSummary(Account account) {
        return new AccountSummaryResponse(
                account.getId(),
                account.getEmail(),
                account.getFullName(),
                account.getRole(),
                account.getStatus(),
                account.isInstructorApproved(),
                account.isProfileProvisioned(),
                account.getLastLoginAt(),
                account.getCreatedAt()
        );
    }
}
