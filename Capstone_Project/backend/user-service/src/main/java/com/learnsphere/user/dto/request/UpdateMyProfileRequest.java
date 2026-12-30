package com.learnsphere.user.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateMyProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
        String fullName,

        @Size(max = 30, message = "Phone number must not exceed 30 characters")
        @Pattern(regexp = "^$|^[+0-9()\\-\\s]{6,30}$", message = "Invalid phone number format")
        String phoneNumber,

        @Size(max = 180) String headline,
        @Size(max = 2000) String bio,
        @Size(max = 500) String avatarUrl,
        @Size(max = 500) String websiteUrl,
        @Size(max = 500) String linkedinUrl,
        @Size(max = 64) String timezone,
        Boolean emailNotifications,

        // Student-specific fields (applied only when caller role is STUDENT)
        @Size(max = 255) String education,
        @Size(max = 500) String interests,

        // Instructor-specific fields (applied only when caller role is INSTRUCTOR)
        @Size(max = 255) String expertise,
        @Size(max = 255) String qualification,
        @Min(value = 0, message = "Years of experience cannot be negative")
        @Max(value = 70, message = "Years of experience must not exceed 70")
        Integer yearsOfExperience
) {
}
