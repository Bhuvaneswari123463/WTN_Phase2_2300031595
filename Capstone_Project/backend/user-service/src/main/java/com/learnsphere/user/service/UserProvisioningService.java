package com.learnsphere.user.service;

import com.learnsphere.user.dto.request.ProvisionUserRequest;
import com.learnsphere.user.dto.request.SyncUserStatusRequest;
import com.learnsphere.user.dto.request.UpdateMyProfileRequest;
import com.learnsphere.user.dto.response.PageResponse;
import com.learnsphere.user.dto.response.PublicInstructorResponse;
import com.learnsphere.user.dto.response.UserProfileResponse;
import com.learnsphere.user.dto.response.UserValidationResponse;
import com.learnsphere.user.entity.ApprovalStatus;

public interface UserProvisioningService {

    UserProfileResponse upsertProfile(String userId, ProvisionUserRequest request);

    UserProfileResponse syncStatus(String userId, SyncUserStatusRequest request);

    UserProfileResponse getProfile(String userId);

    UserProfileResponse updateMyProfile(String authenticatedUserId, UpdateMyProfileRequest request);

    PublicInstructorResponse getPublicInstructorProfile(String instructorId);

    PageResponse<UserProfileResponse> listUsersForAdmin(
            String role, String status, ApprovalStatus approvalStatus, String search, int page, int size, String sort);

    UserValidationResponse validateUser(String userId);
}
