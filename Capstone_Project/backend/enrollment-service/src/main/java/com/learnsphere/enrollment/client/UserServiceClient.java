package com.learnsphere.enrollment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", configuration = FeignInternalKeyConfig.class)
public interface UserServiceClient {

    @GetMapping("/internal/users/{userId}/validate")
    UserValidationDto validateUser(@PathVariable("userId") String userId);

    record UserValidationDto(
            boolean valid,
            String userId,
            String fullName,
            String role,
            String accountStatus,
            boolean instructorApproved,
            String approvalStatus
    ) {
    }
}
