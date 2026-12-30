package com.learnsphere.assessment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", configuration = FeignInternalKeyConfig.class)
public interface UserServiceClient {

    @GetMapping("/internal/users/{userId}/summary")
    InternalUserDto getUser(@PathVariable("userId") String userId);

    record InternalUserDto(
            String id,
            String fullName,
            String email,
            String role,
            String status,
            String instructorApprovalStatus) {}
}
