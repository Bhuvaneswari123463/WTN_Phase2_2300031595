package com.learnsphere.user.controller;

import com.learnsphere.user.dto.request.UpdateMyProfileRequest;
import com.learnsphere.user.dto.response.PublicInstructorResponse;
import com.learnsphere.user.dto.response.UserProfileResponse;
import com.learnsphere.user.service.UserProvisioningService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Personal profile management and public instructor cards")
public class UserController {

    private final UserProvisioningService userService;

    public UserController(UserProvisioningService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "View authenticated user's profile")
    public ResponseEntity<UserProfileResponse> getCurrentUserProfile(Authentication authentication) {
        return ResponseEntity.ok(userService.getProfile(authentication.getName()));
    }

    @PutMapping("/me")
    @Operation(summary = "Update authenticated user's own profile (cannot modify other users)")
    public ResponseEntity<UserProfileResponse> updateCurrentUserProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateMyProfileRequest request
    ) {
        return ResponseEntity.ok(userService.updateMyProfile(authentication.getName(), request));
    }

    @GetMapping("/instructors/{id}")
    @Operation(summary = "View public instructor profile")
    public ResponseEntity<PublicInstructorResponse> getPublicInstructor(@PathVariable String id) {
        return ResponseEntity.ok(userService.getPublicInstructorProfile(id));
    }
}
