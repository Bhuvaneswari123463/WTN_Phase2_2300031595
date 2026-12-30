package com.learnsphere.user.dto.response;

import com.learnsphere.user.entity.ApprovalStatus;

public record PublicInstructorResponse(
        String userId,
        String fullName,
        String headline,
        String bio,
        String avatarUrl,
        String websiteUrl,
        String linkedinUrl,
        String expertise,
        String qualification,
        Integer yearsOfExperience,
        ApprovalStatus approvalStatus
) {
}
