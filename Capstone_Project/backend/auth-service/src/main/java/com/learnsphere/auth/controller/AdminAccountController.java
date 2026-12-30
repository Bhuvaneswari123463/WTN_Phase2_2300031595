package com.learnsphere.auth.controller;

import com.learnsphere.auth.dto.request.UpdateAccountStatusRequest;
import com.learnsphere.auth.dto.request.UpdateInstructorApprovalRequest;
import com.learnsphere.auth.dto.response.AccountSummaryResponse;
import com.learnsphere.auth.dto.response.PageResponse;
import com.learnsphere.auth.entity.AccountStatus;
import com.learnsphere.auth.entity.Role;
import com.learnsphere.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/admin/accounts")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Accounts", description = "Administrator account governance and instructor approval")
public class AdminAccountController {

    private final AuthService authService;

    public AdminAccountController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    @Operation(summary = "List and filter accounts with pagination")
    public ResponseEntity<PageResponse<AccountSummaryResponse>> listAccounts(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return ResponseEntity.ok(authService.listAccounts(role, status, search, page, size, sort));
    }

    @PatchMapping("/{accountId}/status")
    @Operation(summary = "Activate or deactivate a user account")
    public ResponseEntity<AccountSummaryResponse> updateStatus(
            @PathVariable String accountId,
            @Valid @RequestBody UpdateAccountStatusRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(authService.updateAccountStatus(accountId, authentication.getName(), request));
    }

    @PatchMapping("/{accountId}/instructor-approval")
    @Operation(summary = "Approve or revoke an instructor's course publishing permission")
    public ResponseEntity<AccountSummaryResponse> updateInstructorApproval(
            @PathVariable String accountId,
            @Valid @RequestBody UpdateInstructorApprovalRequest request
    ) {
        return ResponseEntity.ok(authService.updateInstructorApproval(accountId, request));
    }
}
