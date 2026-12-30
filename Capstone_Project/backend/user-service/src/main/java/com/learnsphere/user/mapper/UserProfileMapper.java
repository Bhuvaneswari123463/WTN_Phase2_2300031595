package com.learnsphere.user.mapper;

import com.learnsphere.user.dto.response.PublicInstructorResponse;
import com.learnsphere.user.dto.response.UserProfileResponse;
import com.learnsphere.user.entity.ApprovalStatus;
import com.learnsphere.user.entity.InstructorProfile;
import com.learnsphere.user.entity.StudentProfile;
import com.learnsphere.user.entity.UserProfile;

public final class UserProfileMapper {

    private UserProfileMapper() {
    }

    public static UserProfileResponse toResponse(
            UserProfile p, StudentProfile student, InstructorProfile instructor) {
        UserProfileResponse.StudentProfileResponse studentDto = student == null
                ? null
                : new UserProfileResponse.StudentProfileResponse(
                        student.getEducation(),
                        student.getInterests(),
                        student.getCreatedAt()
                );

        UserProfileResponse.InstructorProfileResponse instructorDto = instructor == null
                ? null
                : new UserProfileResponse.InstructorProfileResponse(
                        instructor.getExpertise(),
                        instructor.getQualification(),
                        instructor.getYearsOfExperience(),
                        instructor.getApprovalStatus(),
                        instructor.getReviewNote(),
                        instructor.getReviewedAt()
                );

        return new UserProfileResponse(
                p.getUserId(),
                p.getEmail(),
                p.getFullName(),
                p.getPhoneNumber(),
                p.getRole(),
                p.getAccountStatus(),
                p.isInstructorApproved(),
                p.getHeadline(),
                p.getBio(),
                p.getAvatarUrl(),
                p.getWebsiteUrl(),
                p.getLinkedinUrl(),
                p.getTimezone(),
                p.isEmailNotifications(),
                studentDto,
                instructorDto,
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }

    public static PublicInstructorResponse toPublicInstructor(UserProfile p, InstructorProfile instructor) {
        return new PublicInstructorResponse(
                p.getUserId(),
                p.getFullName(),
                p.getHeadline(),
                p.getBio(),
                p.getAvatarUrl(),
                p.getWebsiteUrl(),
                p.getLinkedinUrl(),
                instructor != null ? instructor.getExpertise() : p.getExpertise(),
                instructor != null ? instructor.getQualification() : null,
                instructor != null ? instructor.getYearsOfExperience() : null,
                instructor != null ? instructor.getApprovalStatus() : ApprovalStatus.PENDING
        );
    }
}
