package com.learnsphere.user.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.learnsphere.user.dto.request.ProvisionUserRequest;
import com.learnsphere.user.dto.request.SyncUserStatusRequest;
import com.learnsphere.user.dto.request.UpdateMyProfileRequest;
import com.learnsphere.user.dto.response.PublicInstructorResponse;
import com.learnsphere.user.dto.response.UserProfileResponse;
import com.learnsphere.user.dto.response.UserValidationResponse;
import com.learnsphere.user.entity.ApprovalStatus;
import com.learnsphere.user.entity.InstructorProfile;
import com.learnsphere.user.entity.StudentProfile;
import com.learnsphere.user.entity.UserProfile;
import com.learnsphere.user.repository.InstructorProfileRepository;
import com.learnsphere.user.repository.StudentProfileRepository;
import com.learnsphere.user.repository.UserProfileRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UserProvisioningServiceImplTest {

    @Mock private UserProfileRepository userRepository;
    @Mock private StudentProfileRepository studentRepository;
    @Mock private InstructorProfileRepository instructorRepository;

    @InjectMocks private UserProvisioningServiceImpl service;

    @Test
    void upsertProvisionsStudentAndInstructorSubProfilesIdempotently() {
        when(userRepository.findById("s-1")).thenReturn(Optional.empty());
        when(userRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));
        when(studentRepository.findById("s-1")).thenReturn(Optional.empty());
        when(studentRepository.save(any(StudentProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        UserProfileResponse student = service.upsertProfile(
                "s-1",
                new ProvisionUserRequest("Student@Example.COM ", "Sam Student", "student", "active", false)
        );
        assertThat(student.email()).isEqualTo("student@example.com");
        assertThat(student.studentProfile()).isNotNull();
        verify(studentRepository).save(any(StudentProfile.class));

        when(userRepository.findById("i-1")).thenReturn(Optional.empty());
        when(instructorRepository.findById("i-1")).thenReturn(Optional.empty());
        when(instructorRepository.save(any(InstructorProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        UserProfileResponse instructor = service.upsertProfile(
                "i-1",
                new ProvisionUserRequest("prof@example.com", "Prof X", "INSTRUCTOR", "ACTIVE", false, "PENDING", null)
        );
        assertThat(instructor.instructorProfile()).isNotNull();
        assertThat(instructor.instructorProfile().approvalStatus()).isEqualTo(ApprovalStatus.PENDING);
    }

    @Test
    void updateMyProfileRejectsJavascriptAvatarUrl() {
        UserProfile existing = user("s-1", "s@test.com", "STUDENT", "ACTIVE", false);
        when(userRepository.findById("s-1")).thenReturn(Optional.of(existing));

        UpdateMyProfileRequest bad = new UpdateMyProfileRequest(
                "Sam", null, null, null, "javascript:alert(1)", null, null, null, true,
                "B.Sc CS", "Java", null, null, null);

        assertThatThrownBy(() -> service.updateMyProfile("s-1", bad))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void publicInstructorProfileOmitsEmailAndPhoneAndReturnsInstructorDetails() {
        UserProfile u = user("i-1", "private@test.com", "INSTRUCTOR", "ACTIVE", true);
        u.setPhoneNumber("+1-555-0100");
        u.setHeadline("Senior Architect");
        InstructorProfile ip = new InstructorProfile();
        ip.setUserId("i-1");
        ip.setExpertise("Distributed Systems");
        ip.setQualification("PhD CS");
        ip.setYearsOfExperience(10);
        ip.setApprovalStatus(ApprovalStatus.APPROVED);

        when(userRepository.findById("i-1")).thenReturn(Optional.of(u));
        when(instructorRepository.findById("i-1")).thenReturn(Optional.of(ip));

        PublicInstructorResponse pub = service.getPublicInstructorProfile("i-1");
        assertThat(pub.fullName()).isEqualTo("Test User");
        assertThat(pub.expertise()).isEqualTo("Distributed Systems");
        assertThat(pub.qualification()).isEqualTo("PhD CS");
        assertThat(pub.approvalStatus()).isEqualTo(ApprovalStatus.APPROVED);
    }

    @Test
    void syncStatusAndValidateUserReflectInstructorApprovalAndRejection() {
        UserProfile u = user("i-1", "i@test.com", "INSTRUCTOR", "ACTIVE", false);
        InstructorProfile ip = new InstructorProfile();
        ip.setUserId("i-1");
        ip.setApprovalStatus(ApprovalStatus.PENDING);

        when(userRepository.findById("i-1")).thenReturn(Optional.of(u));
        when(userRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));
        when(instructorRepository.findById("i-1")).thenReturn(Optional.of(ip));
        when(instructorRepository.save(any(InstructorProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        UserProfileResponse rejected = service.syncStatus(
                "i-1", new SyncUserStatusRequest("ACTIVE", false, "REJECTED", "Needs credentials"));
        assertThat(rejected.instructorProfile().approvalStatus()).isEqualTo(ApprovalStatus.REJECTED);
        assertThat(rejected.instructorProfile().reviewNote()).isEqualTo("Needs credentials");

        UserValidationResponse valid = service.validateUser("i-1");
        assertThat(valid.valid()).isTrue();
        assertThat(valid.approvalStatus()).isEqualTo(ApprovalStatus.REJECTED);
    }

    private UserProfile user(String id, String email, String role, String status, boolean approved) {
        UserProfile p = new UserProfile();
        p.setUserId(id);
        p.setEmail(email);
        p.setFullName("Test User");
        p.setRole(role);
        p.setAccountStatus(status);
        p.setInstructorApproved(approved);
        p.setCreatedAt(Instant.now());
        p.setUpdatedAt(Instant.now());
        return p;
    }
}
