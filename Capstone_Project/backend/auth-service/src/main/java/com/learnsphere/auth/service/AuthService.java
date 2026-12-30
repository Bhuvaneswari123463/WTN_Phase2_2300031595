package com.learnsphere.auth.service;

import com.learnsphere.auth.dto.request.ChangePasswordRequest;
import com.learnsphere.auth.dto.request.ForgotPasswordRequest;
import com.learnsphere.auth.dto.request.LoginRequest;
import com.learnsphere.auth.dto.request.RegisterRequest;
import com.learnsphere.auth.dto.request.ResetPasswordRequest;
import com.learnsphere.auth.dto.request.UpdateAccountStatusRequest;
import com.learnsphere.auth.dto.request.UpdateInstructorApprovalRequest;
import com.learnsphere.auth.dto.response.AccountSummaryResponse;
import com.learnsphere.auth.dto.response.AuthResponse;
import com.learnsphere.auth.dto.response.PageResponse;
import com.learnsphere.auth.entity.AccountStatus;
import com.learnsphere.auth.entity.Role;

public interface AuthService {

    AuthResult register(RegisterRequest request, String userAgent);

    AuthResult login(LoginRequest request, String userAgent);

    AuthResult refresh(String rawRefreshToken, String userAgent);

    void logout(String rawRefreshToken);

    void forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);

    void changePassword(String accountId, ChangePasswordRequest request);

    AccountSummaryResponse getCurrentUser(String accountId);

    PageResponse<AccountSummaryResponse> listAccounts(
            Role role, AccountStatus status, String search, int page, int size, String sort);

    AccountSummaryResponse updateAccountStatus(String accountId, String actorAdminId, UpdateAccountStatusRequest request);

    AccountSummaryResponse updateInstructorApproval(String accountId, UpdateInstructorApprovalRequest request);

    record AuthResult(AuthResponse response, String rawRefreshToken) {
    }
}
