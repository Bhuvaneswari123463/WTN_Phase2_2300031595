package com.learnsphere.user.controller;

import com.learnsphere.user.dto.response.PageResponse;
import com.learnsphere.user.dto.response.UserProfileResponse;
import com.learnsphere.user.entity.ApprovalStatus;
import com.learnsphere.user.service.UserProvisioningService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Users", description = "Administrator user directory and profile inspection")
public class AdminUserController {

    private final UserProvisioningService userService;

    public AdminUserController(UserProvisioningService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "List users with pagination, search, role, status, and approval filters")
    public ResponseEntity<PageResponse<UserProfileResponse>> listUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) ApprovalStatus approvalStatus,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return ResponseEntity.ok(userService.listUsersForAdmin(role, status, approvalStatus, search, page, size, sort));
    }

    @GetMapping("/{id}")
    @Operation(summary = "View any user profile (admin only)")
    public ResponseEntity<UserProfileResponse> getUser(@PathVariable String id) {
        return ResponseEntity.ok(userService.getProfile(id));
    }
}
