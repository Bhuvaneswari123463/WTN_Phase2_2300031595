package com.learnsphere.auth.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "user-service", configuration = FeignInternalKeyConfig.class)
public interface UserServiceClient {

    @PutMapping("/internal/users/{userId}")
    void upsertProfile(@PathVariable("userId") String userId, @RequestBody ProvisionUserPayload payload);

    @PatchMapping("/internal/users/{userId}/status")
    void syncStatus(@PathVariable("userId") String userId, @RequestBody SyncUserStatusPayload payload);

    record ProvisionUserPayload(
            String email,
            String fullName,
            String role,
            String accountStatus,
            boolean instructorApproved,
            String approvalStatus,
            String reviewNote
    ) {
    }

    record SyncUserStatusPayload(
            String accountStatus,
            boolean instructorApproved,
            String approvalStatus,
            String reviewNote
    ) {
    }
}
