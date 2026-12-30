package com.learnsphere.user.dto.response;

import com.learnsphere.user.entity.ApprovalStatus;
import java.time.Instant;

public record UserProfileResponse(
        String userId,
        String email,
        String fullName,
        String phoneNumber,
        String role,
        String accountStatus,
        boolean instructorApproved,
        String headline,
        String bio,
        String avatarUrl,
        String websiteUrl,
        String linkedinUrl,
        String timezone,
        boolean emailNotifications,
        StudentProfileResponse studentProfile,
        InstructorProfileResponse instructorProfile,
        Instant createdAt,
        Instant updatedAt
) {
    public record StudentProfileResponse(
            String education,
            String interests,
            Instant createdAt
    ) {}

    public record InstructorProfileResponse(
            String expertise,
            String qualification,
            Integer yearsOfExperience,
            ApprovalStatus approvalStatus,
            String reviewNote,
            Instant reviewedAt
    ) {}
}
