package com.learnsphere.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.learnsphere.assessment.client.CourseServiceClient;
import com.learnsphere.assessment.client.EnrollmentServiceClient;
import com.learnsphere.assessment.client.UserServiceClient;
import com.learnsphere.assessment.dto.request.AssessmentRequests.AssignmentRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.GradeSubmissionRequest;
import com.learnsphere.assessment.entity.AssessmentEnums.AssessmentStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.FileScope;
import com.learnsphere.assessment.entity.AssessmentEnums.SubmissionStatus;
import com.learnsphere.assessment.entity.AssessmentFile;
import com.learnsphere.assessment.entity.Assignment;
import com.learnsphere.assessment.entity.AssignmentSubmission;
import com.learnsphere.assessment.exception.AssessmentException;
import com.learnsphere.assessment.repository.AssessmentFileRepository;
import com.learnsphere.assessment.repository.AssessmentSyncQueueRepository;
import com.learnsphere.assessment.repository.AssignmentAttachmentRepository;
import com.learnsphere.assessment.repository.AssignmentRepository;
import com.learnsphere.assessment.repository.AssignmentSubmissionRepository;
import com.learnsphere.assessment.repository.QuizRepository;
import com.learnsphere.assessment.repository.SubmissionAttachmentRepository;
import com.learnsphere.assessment.repository.SubmissionGradeRepository;
import com.learnsphere.assessment.repository.SubmissionHistoryRepository;
import com.learnsphere.assessment.service.AssessmentStorageService;
import com.learnsphere.assessment.service.AssessmentSyncCoordinator;
import com.learnsphere.assessment.service.impl.AssignmentServiceImpl;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceImplTest {

    @Mock AssignmentRepository assignmentRepo;
    @Mock AssignmentAttachmentRepository assignAttRepo;
    @Mock AssignmentSubmissionRepository submissionRepo;
    @Mock SubmissionAttachmentRepository subAttRepo;
    @Mock SubmissionGradeRepository gradeRepo;
    @Mock SubmissionHistoryRepository historyRepo;
    @Mock AssessmentFileRepository fileRepo;
    @Mock QuizRepository quizRepo;
    @Mock AssessmentSyncQueueRepository syncQueueRepo;
    @Mock AssessmentStorageService storageService;
    @Mock AssessmentSyncCoordinator syncCoordinator;
    @Mock CourseServiceClient courseClient;
    @Mock EnrollmentServiceClient enrollmentClient;
    @Mock UserServiceClient userClient;

    private AssignmentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AssignmentServiceImpl(
                assignmentRepo, assignAttRepo, submissionRepo, subAttRepo, gradeRepo, historyRepo,
                fileRepo, quizRepo, syncQueueRepo, storageService, syncCoordinator,
                courseClient, enrollmentClient, userClient);
    }

    @Test
    void rejectsInvalidMarksAndUnauthorizedInstructor() {
        when(courseClient.getCourseSummary("c1")).thenReturn(
                new CourseServiceClient.CourseSummaryDto(true, "c1", "Java", "java", "inst1", "Dr J", null, "PUBLISHED", 1, 60));
        when(courseClient.checkOwnership("c1", "inst1")).thenReturn(new CourseServiceClient.CourseOwnershipDto("c1", "inst1", true));
        when(courseClient.checkOwnership("c1", "inst2")).thenReturn(new CourseServiceClient.CourseOwnershipDto("c1", "inst2", false));

        AssignmentRequest badMarks = new AssignmentRequest("c1", null, "A1", "desc", "do it",
                new BigDecimal("50"), new BigDecimal("60"), null, false, true, null, 3);
        assertThatThrownBy(() -> service.createAssignment("inst1", "INSTRUCTOR", badMarks))
                .isInstanceOf(AssessmentException.class);

        AssignmentRequest ok = new AssignmentRequest("c1", null, "A1", "desc", "do it",
                new BigDecimal("100"), new BigDecimal("60"), null, false, true, null, 3);
        assertThatThrownBy(() -> service.createAssignment("inst2", "INSTRUCTOR", ok))
                .isInstanceOf(AssessmentException.class)
                .hasMessageContaining("owning instructor");
    }

    @Test
    void enforcesDeadlineAndSubmissionDoesNotAutoPass() {
        Assignment a = makePublishedAssignment("a1", "c1", Instant.now().minus(2, ChronoUnit.HOURS), false);
        when(assignmentRepo.findById("a1")).thenReturn(Optional.of(a));
        when(enrollmentClient.checkEnrollment("stu1", "c1")).thenReturn(new EnrollmentServiceClient.EnrollmentCheckDto(true, "e1", "ACTIVE"));

        assertThatThrownBy(() -> service.submitAssignment("a1", "stu1", "my answer", List.of()))
                .isInstanceOf(AssessmentException.class)
                .hasMessageContaining("deadline");

        a.setDueAt(Instant.now().plus(2, ChronoUnit.DAYS));
        when(submissionRepo.findByAssignmentIdAndStudentIdOrderByAttemptNumberDesc("a1", "stu1")).thenReturn(List.of());
        when(userClient.getUser("stu1")).thenReturn(new UserServiceClient.InternalUserDto("stu1", "Aarav", "a@b.c", "STUDENT", "ACTIVE", null));
        when(submissionRepo.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(subAttRepo.findBySubmissionIdOrderByCreatedAtAsc(any())).thenReturn(List.of());
        when(gradeRepo.findBySubmissionIdOrderByCreatedAtDesc(any())).thenReturn(List.of());
        when(historyRepo.findBySubmissionIdOrderByCreatedAtDesc(any())).thenReturn(List.of());

        var sub = service.submitAssignment("a1", "stu1", "class Calc {}", List.of());
        assertThat(sub.status()).isEqualTo(SubmissionStatus.SUBMITTED);
        verify(syncCoordinator).syncStudentStatus(eq("c1"), eq("stu1"), eq("a1"), eq("ASSIGNMENT"),
                eq("SUBMITTED"), eq(false), eq(null), eq(1), eq(null));
    }

    @Test
    void gradesSubmissionAndRejectsMarksOutOfRange() {
        Assignment a = makePublishedAssignment("a1", "c1", null, true);
        AssignmentSubmission sub = new AssignmentSubmission();
        sub.setId("s1");
        sub.setAssignment(a);
        sub.setCourseId("c1");
        sub.setStudentId("stu1");
        sub.setStudentName("Aarav");
        sub.setStatus(SubmissionStatus.SUBMITTED);
        sub.setAttemptNumber(1);
        sub.setSubmittedAt(Instant.now());

        when(submissionRepo.findById("s1")).thenReturn(Optional.of(sub));
        when(courseClient.checkOwnership("c1", "inst1")).thenReturn(new CourseServiceClient.CourseOwnershipDto("c1", "inst1", true));
        when(submissionRepo.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(gradeRepo.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(submissionRepo.existsByAssignmentIdAndStudentIdAndPassedTrue("a1", "stu1")).thenReturn(false);
        when(submissionRepo.countByAssignmentIdAndStudentId("a1", "stu1")).thenReturn(1L);
        when(subAttRepo.findBySubmissionIdOrderByCreatedAtAsc("s1")).thenReturn(List.of());
        when(gradeRepo.findBySubmissionIdOrderByCreatedAtDesc("s1")).thenReturn(List.of());
        when(historyRepo.findBySubmissionIdOrderByCreatedAtDesc("s1")).thenReturn(List.of());

        assertThatThrownBy(() -> service.gradeSubmission("s1", "inst1", "INSTRUCTOR",
                new GradeSubmissionRequest(new BigDecimal("150"), "too high")))
                .isInstanceOf(AssessmentException.class);

        var failed = service.gradeSubmission("s1", "inst1", "INSTRUCTOR",
                new GradeSubmissionRequest(new BigDecimal("40"), "needs work"));
        assertThat(failed.passed()).isFalse();
        assertThat(failed.percentage()).isEqualByComparingTo("40.00");

        when(submissionRepo.existsByAssignmentIdAndStudentIdAndPassedTrue("a1", "stu1")).thenReturn(true);
        var passed = service.gradeSubmission("s1", "inst1", "INSTRUCTOR",
                new GradeSubmissionRequest(new BigDecimal("85"), "great job"));
        assertThat(passed.passed()).isTrue();
        assertThat(passed.percentage()).isEqualByComparingTo("85.00");
        verify(syncCoordinator).syncStudentStatus(eq("c1"), eq("stu1"), eq("a1"), eq("ASSIGNMENT"),
                eq("GRADED"), eq(true), any(), anyInt(), any());
    }

    @Test
    void preventsOtherStudentsFromDownloadingPrivateSubmissions() {
        AssessmentFile f = new AssessmentFile();
        f.setId("f1");
        f.setCourseId("c1");
        f.setOwnerId("stu1");
        f.setFileScope(FileScope.SUBMISSION_ATTACHMENT);
        when(fileRepo.findById("f1")).thenReturn(Optional.of(f));

        assertThatThrownBy(() -> service.authorizeFileDownload("f1", "stu2", "STUDENT"))
                .isInstanceOf(AssessmentException.class)
                .hasMessageContaining("another student");
        assertThat(service.authorizeFileDownload("f1", "stu1", "STUDENT")).isSameAs(f);
    }

    private Assignment makePublishedAssignment(String id, String courseId, Instant due, boolean lateAllowed) {
        Assignment a = new Assignment();
        a.setId(id);
        a.setCourseId(courseId);
        a.setInstructorId("inst1");
        a.setTitle("Java Calculator");
        a.setInstructions("Build a CLI calculator");
        a.setMaxMarks(new BigDecimal("100.00"));
        a.setPassingMarks(new BigDecimal("60.00"));
        a.setDueAt(due);
        a.setLateSubmissionAllowed(lateAllowed);
        a.setAllowedFormats("JAVA,PDF,TXT");
        a.setMaxAttempts(2);
        a.setStatus(AssessmentStatus.PUBLISHED);
        return a;
    }
}
