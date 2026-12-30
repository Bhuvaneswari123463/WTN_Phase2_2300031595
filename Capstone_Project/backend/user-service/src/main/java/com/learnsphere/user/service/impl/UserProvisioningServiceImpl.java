package com.learnsphere.user.service.impl;

import com.learnsphere.user.dto.request.ProvisionUserRequest;
import com.learnsphere.user.dto.request.SyncUserStatusRequest;
import com.learnsphere.user.dto.request.UpdateMyProfileRequest;
import com.learnsphere.user.dto.response.PageResponse;
import com.learnsphere.user.dto.response.PublicInstructorResponse;
import com.learnsphere.user.dto.response.UserProfileResponse;
import com.learnsphere.user.dto.response.UserValidationResponse;
import com.learnsphere.user.entity.ApprovalStatus;
import com.learnsphere.user.entity.InstructorProfile;
import com.learnsphere.user.entity.StudentProfile;
import com.learnsphere.user.entity.UserProfile;
import com.learnsphere.user.mapper.UserProfileMapper;
import com.learnsphere.user.repository.InstructorProfileRepository;
import com.learnsphere.user.repository.StudentProfileRepository;
import com.learnsphere.user.repository.UserProfileRepository;
import com.learnsphere.user.service.UserProvisioningService;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserProvisioningServiceImpl implements UserProvisioningService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "fullName", "email", "role", "accountStatus");

    private final UserProfileRepository userRepository;
    private final StudentProfileRepository studentRepository;
    private final InstructorProfileRepository instructorRepository;

    public UserProvisioningServiceImpl(
            UserProfileRepository userRepository,
            StudentProfileRepository studentRepository,
            InstructorProfileRepository instructorRepository
    ) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.instructorRepository = instructorRepository;
    }

    @Override
    @Transactional
    public UserProfileResponse upsertProfile(String userId, ProvisionUserRequest request) {
        Instant now = Instant.now();
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        String role = request.role().trim().toUpperCase(Locale.ROOT);
        String status = request.accountStatus().trim().toUpperCase(Locale.ROOT);

        UserProfile profile = userRepository.findById(userId).orElseGet(() -> {
            UserProfile created = new UserProfile();
            created.setUserId(userId);
            created.setCreatedAt(now);
            created.setTimezone("UTC");
            created.setEmailNotifications(true);
            return created;
        });

        profile.setEmail(normalizedEmail);
        profile.setFullName(request.fullName().trim());
        profile.setRole(role);
        profile.setAccountStatus(status);
        profile.setInstructorApproved(request.instructorApproved());
        profile.setUpdatedAt(now);
        profile = userRepository.save(profile);

        StudentProfile student = null;
        InstructorProfile instructor = null;
        if ("STUDENT".equals(role)) {
            student = ensureStudentProfile(userId, now);
        } else if ("INSTRUCTOR".equals(role)) {
            instructor = ensureInstructorProfile(userId, now);
            ApprovalStatus approval = resolveApprovalStatus(request.approvalStatus(), request.instructorApproved());
            instructor.setApprovalStatus(approval);
            if (StringUtils.hasText(request.reviewNote())) {
                instructor.setReviewNote(request.reviewNote().trim());
                instructor.setReviewedAt(now);
            }
            instructor.setUpdatedAt(now);
            instructor = instructorRepository.save(instructor);
        }
        return UserProfileMapper.toResponse(profile, student, instructor);
    }

    @Override
    @Transactional
    public UserProfileResponse syncStatus(String userId, SyncUserStatusRequest request) {
        Instant now = Instant.now();
        UserProfile profile = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile not found"));
        profile.setAccountStatus(request.accountStatus().trim().toUpperCase(Locale.ROOT));
        profile.setInstructorApproved(request.instructorApproved());
        profile.setUpdatedAt(now);
        profile = userRepository.save(profile);

        StudentProfile student = null;
        InstructorProfile instructor = null;
        if ("STUDENT".equals(profile.getRole())) {
            student = studentRepository.findById(userId).orElse(null);
        } else if ("INSTRUCTOR".equals(profile.getRole())) {
            instructor = ensureInstructorProfile(userId, now);
            instructor.setApprovalStatus(resolveApprovalStatus(request.approvalStatus(), request.instructorApproved()));
            if (request.reviewNote() != null) {
                instructor.setReviewNote(request.reviewNote().trim());
            }
            if (StringUtils.hasText(request.approvalStatus())) {
                instructor.setReviewedAt(now);
            }
            instructor.setUpdatedAt(now);
            instructor = instructorRepository.save(instructor);
        }
        return UserProfileMapper.toResponse(profile, student, instructor);
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(String userId) {
        UserProfile profile = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile not found"));
        return enrich(profile);
    }

    @Override
    @Transactional
    public UserProfileResponse updateMyProfile(String authenticatedUserId, UpdateMyProfileRequest request) {
        Instant now = Instant.now();
        UserProfile profile = userRepository.findById(authenticatedUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile not found"));

        validateSafeUrl(request.avatarUrl(), "avatarUrl", true);
        validateSafeUrl(request.websiteUrl(), "websiteUrl", false);
        validateSafeUrl(request.linkedinUrl(), "linkedinUrl", false);

        profile.setFullName(request.fullName().trim());
        profile.setPhoneNumber(blankToNull(request.phoneNumber()));
        profile.setHeadline(blankToNull(request.headline()));
        profile.setBio(blankToNull(request.bio()));
        profile.setAvatarUrl(blankToNull(request.avatarUrl()));
        profile.setWebsiteUrl(blankToNull(request.websiteUrl()));
        profile.setLinkedinUrl(blankToNull(request.linkedinUrl()));
        if (StringUtils.hasText(request.timezone())) {
            profile.setTimezone(request.timezone().trim());
        }
        if (request.emailNotifications() != null) {
            profile.setEmailNotifications(request.emailNotifications());
        }
        profile.setUpdatedAt(now);

        StudentProfile student = null;
        InstructorProfile instructor = null;
        if ("STUDENT".equals(profile.getRole())) {
            student = ensureStudentProfile(authenticatedUserId, now);
            student.setEducation(blankToNull(request.education()));
            student.setInterests(blankToNull(request.interests()));
            student.setUpdatedAt(now);
            student = studentRepository.save(student);
        } else if ("INSTRUCTOR".equals(profile.getRole())) {
            instructor = ensureInstructorProfile(authenticatedUserId, now);
            instructor.setExpertise(blankToNull(request.expertise()));
            instructor.setQualification(blankToNull(request.qualification()));
            instructor.setYearsOfExperience(request.yearsOfExperience());
            instructor.setUpdatedAt(now);
            instructor = instructorRepository.save(instructor);
            profile.setExpertise(instructor.getExpertise());
        }

        profile = userRepository.save(profile);
        return UserProfileMapper.toResponse(profile, student, instructor);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicInstructorResponse getPublicInstructorProfile(String instructorId) {
        UserProfile profile = userRepository.findById(instructorId)
                .filter(u -> "INSTRUCTOR".equals(u.getRole()) && "ACTIVE".equals(u.getAccountStatus()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Instructor profile not found"));
        InstructorProfile instructor = instructorRepository.findById(instructorId).orElse(null);
        return UserProfileMapper.toPublicInstructor(profile, instructor);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserProfileResponse> listUsersForAdmin(
            String role, String status, ApprovalStatus approvalStatus, String search, int page, int size, String sort) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Sort resolvedSort = parseSort(sort);
        String cleanRole = StringUtils.hasText(role) ? role.trim().toUpperCase(Locale.ROOT) : null;
        String cleanStatus = StringUtils.hasText(status) ? status.trim().toUpperCase(Locale.ROOT) : null;
        String cleanSearch = StringUtils.hasText(search) ? search.trim() : null;

        Page<UserProfile> results = userRepository.searchUsers(
                cleanRole, cleanStatus, approvalStatus, cleanSearch, PageRequest.of(safePage, safeSize, resolvedSort));
        List<UserProfileResponse> content = results.getContent().stream().map(this::enrich).toList();
        return new PageResponse<>(
                content,
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.isFirst(),
                results.isLast(),
                resolvedSort.toString()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public UserValidationResponse validateUser(String userId) {
        return userRepository.findById(userId)
                .map(profile -> {
                    ApprovalStatus approval = null;
                    if ("INSTRUCTOR".equals(profile.getRole())) {
                        approval = instructorRepository.findById(userId)
                                .map(InstructorProfile::getApprovalStatus)
                                .orElse(profile.isInstructorApproved() ? ApprovalStatus.APPROVED : ApprovalStatus.PENDING);
                    }
                    return new UserValidationResponse(
                            "ACTIVE".equals(profile.getAccountStatus()),
                            profile.getUserId(),
                            profile.getFullName(),
                            profile.getRole(),
                            profile.getAccountStatus(),
                            profile.isInstructorApproved(),
                            approval
                    );
                })
                .orElse(new UserValidationResponse(false, userId, null, null, null, false, null));
    }

    private UserProfileResponse enrich(UserProfile profile) {
        StudentProfile student = "STUDENT".equals(profile.getRole())
                ? studentRepository.findById(profile.getUserId()).orElse(null)
                : null;
        InstructorProfile instructor = "INSTRUCTOR".equals(profile.getRole())
                ? instructorRepository.findById(profile.getUserId()).orElse(null)
                : null;
        return UserProfileMapper.toResponse(profile, student, instructor);
    }

    private StudentProfile ensureStudentProfile(String userId, Instant now) {
        return studentRepository.findById(userId).orElseGet(() -> {
            StudentProfile s = new StudentProfile();
            s.setUserId(userId);
            s.setCreatedAt(now);
            s.setUpdatedAt(now);
            return studentRepository.save(s);
        });
    }

    private InstructorProfile ensureInstructorProfile(String userId, Instant now) {
        return instructorRepository.findById(userId).orElseGet(() -> {
            InstructorProfile i = new InstructorProfile();
            i.setUserId(userId);
            i.setApprovalStatus(ApprovalStatus.PENDING);
            i.setCreatedAt(now);
            i.setUpdatedAt(now);
            return instructorRepository.save(i);
        });
    }

    private ApprovalStatus resolveApprovalStatus(String raw, boolean approvedFlag) {
        if (StringUtils.hasText(raw)) {
            try {
                return ApprovalStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid approval status");
            }
        }
        return approvedFlag ? ApprovalStatus.APPROVED : ApprovalStatus.PENDING;
    }

    private void validateSafeUrl(String url, String fieldName, boolean allowRelativeContentPath) {
        if (!StringUtils.hasText(url)) {
            return;
        }
        String trimmed = url.trim();
        if (allowRelativeContentPath && trimmed.startsWith("/api/content/public/avatars/")) {
            return;
        }
        if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid URL scheme for " + fieldName);
    }

    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private Sort parseSort(String sort) {
        if (!StringUtils.hasText(sort)) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            field = "createdAt";
        }
        Sort.Direction dir = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return Sort.by(dir, field);
    }
}
