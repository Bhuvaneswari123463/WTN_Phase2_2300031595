package com.learnsphere.user.controller;

import com.learnsphere.user.dto.request.ProvisionUserRequest;
import com.learnsphere.user.dto.request.SyncUserStatusRequest;
import com.learnsphere.user.dto.response.UserProfileResponse;
import com.learnsphere.user.dto.response.UserValidationResponse;
import com.learnsphere.user.service.UserProvisioningService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/users")
public class InternalUserController {

    private final UserProvisioningService provisioningService;

    public InternalUserController(UserProvisioningService provisioningService) {
        this.provisioningService = provisioningService;
    }

    @PutMapping("/{userId}")
    public ResponseEntity<UserProfileResponse> upsertProfile(
            @PathVariable String userId,
            @Valid @RequestBody ProvisionUserRequest request
    ) {
        return ResponseEntity.ok(provisioningService.upsertProfile(userId, request));
    }

    @PatchMapping("/{userId}/status")
    public ResponseEntity<UserProfileResponse> syncStatus(
            @PathVariable String userId,
            @Valid @RequestBody SyncUserStatusRequest request
    ) {
        return ResponseEntity.ok(provisioningService.syncStatus(userId, request));
    }

    @GetMapping("/{userId}/summary")
    public ResponseEntity<UserProfileResponse> getSummary(@PathVariable String userId) {
        return ResponseEntity.ok(provisioningService.getProfile(userId));
    }

    @GetMapping("/{userId}/validate")
    public ResponseEntity<UserValidationResponse> validateUser(@PathVariable String userId) {
        return ResponseEntity.ok(provisioningService.validateUser(userId));
    }
}
