package com.learnsphere.enrollment.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.learnsphere.enrollment.client.CourseServiceClient;
import com.learnsphere.enrollment.client.UserServiceClient;
import com.learnsphere.enrollment.dto.request.CancelEnrollmentRequest;
import com.learnsphere.enrollment.dto.request.EnrollRequest;
import com.learnsphere.enrollment.dto.request.LessonProgressRequest;
import com.learnsphere.enrollment.dto.request.ReviewReplyRequest;
import com.learnsphere.enrollment.dto.request.ReviewRequest;
import com.learnsphere.enrollment.dto.response.EnrollmentResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ProgressSummaryResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ReviewResponse;
import com.learnsphere.enrollment.entity.CourseAssessmentRegistry;
import com.learnsphere.enrollment.entity.CourseLessonRegistry;
import com.learnsphere.enrollment.entity.CourseReview;
import com.learnsphere.enrollment.entity.Enrollment;
import com.learnsphere.enrollment.entity.EnrollmentStatus;
import com.learnsphere.enrollment.entity.LessonProgress;
import com.learnsphere.enrollment.entity.RatingSyncQueue;
import com.learnsphere.enrollment.entity.StudentAssessmentCompletion;
import com.learnsphere.enrollment.dto.request.StudentAssessmentStatusRequest;
import com.learnsphere.enrollment.exception.EnrollmentException;
import com.learnsphere.enrollment.repository.CourseAssessmentRegistryRepository;
import com.learnsphere.enrollment.repository.CourseAssessmentSyncStateRepository;
import com.learnsphere.enrollment.repository.CourseCompletionHistoryRepository;
import com.learnsphere.enrollment.repository.CourseCompletionRecordRepository;
import com.learnsphere.enrollment.repository.CourseLessonRegistryRepository;
import com.learnsphere.enrollment.repository.CourseReviewRepository;
import com.learnsphere.enrollment.repository.EnrollmentRepository;
import com.learnsphere.enrollment.repository.EnrollmentStatusHistoryRepository;
import com.learnsphere.enrollment.repository.LessonProgressRepository;
import com.learnsphere.enrollment.repository.RatingSyncQueueRepository;
import com.learnsphere.enrollment.repository.ReviewReplyRepository;
import com.learnsphere.enrollment.repository.StudentAssessmentCompletionRepository;
import com.learnsphere.enrollment.service.EnrollmentService;
import com.learnsphere.enrollment.service.LessonValidationProvider;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceImplTest {

    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private EnrollmentStatusHistoryRepository historyRepository;
    @Mock private LessonProgressRepository progressRepository;
    @Mock private CourseReviewRepository reviewRepository;
    @Mock private ReviewReplyRepository replyRepository;
    @Mock private RatingSyncQueueRepository syncQueueRepository;
    @Mock private CourseLessonRegistryRepository lessonRegistryRepository;
    @Mock private CourseAssessmentRegistryRepository assessmentRegistryRepository;
    @Mock private CourseAssessmentSyncStateRepository assessmentSyncStateRepository;
    @Mock private StudentAssessmentCompletionRepository studentAssessmentRepository;
    @Mock private CourseCompletionRecordRepository completionRecordRepository;
    @Mock private CourseCompletionHistoryRepository completionHistoryRepository;
    @Mock private UserServiceClient userServiceClient;
    @Mock private CourseServiceClient courseServiceClient;
    @Mock private LessonValidationProvider lessonValidationProvider;

    private RatingSyncCoordinator ratingSyncCoordinator;
    private EnrollmentServiceImpl service;

    @BeforeEach
    void setUp() {
        ratingSyncCoordinator = new RatingSyncCoordinator(courseServiceClient, syncQueueRepository);
        service = new EnrollmentServiceImpl(
                enrollmentRepository, historyRepository, progressRepository,
                reviewRepository, replyRepository, syncQueueRepository, lessonRegistryRepository,
                assessmentRegistryRepository, assessmentSyncStateRepository,
                studentAssessmentRepository, completionRecordRepository, completionHistoryRepository,
                userServiceClient, courseServiceClient, lessonValidationProvider, ratingSyncCoordinator);
    }

    private UserServiceClient.UserValidationDto activeStudent(String id) {
        return new UserServiceClient.UserValidationDto(true, id, "Ada Student", "STUDENT", "ACTIVE", false, null);
    }

    private CourseServiceClient.CourseSummaryDto course(String id, String status) {
        return new CourseServiceClient.CourseSummaryDto(
                true, id, "Java 21", "java-21", "inst-1", "Dr. Java", null, status, 2, 120);
    }

    private Enrollment enrollment(String id, String studentId, String courseId, EnrollmentStatus status, BigDecimal pct) {
        Enrollment e = new Enrollment();
        e.setId(id);
        e.setStudentId(studentId);
        e.setStudentName("Ada Student");
        e.setCourseId(courseId);
        e.setCourseTitleSnapshot("Java 21");
        e.setInstructorId("inst-1");
        e.setInstructorNameSnapshot("Dr. Java");
        e.setStatus(status);
        e.setProgressPercentage(pct);
        e.setEnrolledAt(Instant.now());
        e.setUpdatedAt(Instant.now());
        return e;
    }

    @Test
    void enrollSucceedsForActiveStudentInPublishedCourse() {
        when(userServiceClient.validateUser("stu-1")).thenReturn(activeStudent("stu-1"));
        when(courseServiceClient.getCourseSummary("c-1")).thenReturn(course("c-1", "PUBLISHED"));
        when(enrollmentRepository.findByStudentIdAndCourseId("stu-1", "c-1")).thenReturn(Optional.empty());
        when(enrollmentRepository.saveAndFlush(any(Enrollment.class))).thenAnswer(inv -> inv.getArgument(0));

        EnrollmentService.EnrollResult res = service.enroll("stu-1", new EnrollRequest("c-1"));

        assertThat(res.created()).isTrue();
        assertThat(res.enrollment().status()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(res.enrollment().progressPercentage()).isEqualByComparingTo("0.00");
        verify(historyRepository).save(any());
    }

    @Test
    void enrollIsIdempotentWhenAlreadyActive() {
        when(userServiceClient.validateUser("stu-1")).thenReturn(activeStudent("stu-1"));
        when(courseServiceClient.getCourseSummary("c-1")).thenReturn(course("c-1", "PUBLISHED"));
        when(enrollmentRepository.findByStudentIdAndCourseId("stu-1", "c-1"))
                .thenReturn(Optional.of(enrollment("e-1", "stu-1", "c-1", EnrollmentStatus.ACTIVE, BigDecimal.ZERO)));

        EnrollmentService.EnrollResult res = service.enroll("stu-1", new EnrollRequest("c-1"));

        assertThat(res.created()).isFalse();
        assertThat(res.enrollment().id()).isEqualTo("e-1");
        verify(enrollmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void enrollHandlesConcurrentDuplicateRaceIdempotently() {
        Enrollment winner = enrollment("e-win", "stu-1", "c-1", EnrollmentStatus.ACTIVE, BigDecimal.ZERO);
        when(userServiceClient.validateUser("stu-1")).thenReturn(activeStudent("stu-1"));
        when(courseServiceClient.getCourseSummary("c-1")).thenReturn(course("c-1", "PUBLISHED"));
        when(enrollmentRepository.findByStudentIdAndCourseId("stu-1", "c-1"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(winner));
        when(enrollmentRepository.saveAndFlush(any(Enrollment.class)))
                .thenThrow(new DataIntegrityViolationException("uk_enrollments_student_course"));

        EnrollmentService.EnrollResult res = service.enroll("stu-1", new EnrollRequest("c-1"));

        assertThat(res.created()).isFalse();
        assertThat(res.enrollment().id()).isEqualTo("e-win");
    }

    @Test
    void enrollRejectsDeactivatedStudentAndInstructorRole() {
        when(userServiceClient.validateUser("stu-off")).thenReturn(
                new UserServiceClient.UserValidationDto(false, "stu-off", "Off", "STUDENT", "DEACTIVATED", false, null));
        assertThatThrownBy(() -> service.enroll("stu-off", new EnrollRequest("c-1")))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.FORBIDDEN);

        when(userServiceClient.validateUser("inst-1")).thenReturn(
                new UserServiceClient.UserValidationDto(true, "inst-1", "Prof", "INSTRUCTOR", "ACTIVE", true, "APPROVED"));
        assertThatThrownBy(() -> service.enroll("inst-1", new EnrollRequest("c-1")))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.FORBIDDEN);
    }

    @Test
    void enrollRejectsDraftArchivedAndMissingCourses() {
        when(userServiceClient.validateUser("stu-1")).thenReturn(activeStudent("stu-1"));
        when(courseServiceClient.getCourseSummary("c-draft")).thenReturn(course("c-draft", "DRAFT"));
        assertThatThrownBy(() -> service.enroll("stu-1", new EnrollRequest("c-draft")))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.CONFLICT);

        when(courseServiceClient.getCourseSummary("c-arch")).thenReturn(course("c-arch", "ARCHIVED"));
        assertThatThrownBy(() -> service.enroll("stu-1", new EnrollRequest("c-arch")))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.CONFLICT);

        when(courseServiceClient.getCourseSummary("c-missing")).thenReturn(
                new CourseServiceClient.CourseSummaryDto(false, "c-missing", null, null, null, null, null, null, 0, 0));
        assertThatThrownBy(() -> service.enroll("stu-1", new EnrollRequest("c-missing")))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.NOT_FOUND);
    }

    @Test
    void enrollReturns503WhenDownstreamUserServiceUnavailable() {
        when(userServiceClient.validateUser("stu-1")).thenThrow(new RuntimeException("connection refused"));
        assertThatThrownBy(() -> service.enroll("stu-1", new EnrollRequest("c-1")))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void cancelAndReenrollPolicyWorksSafely() {
        Enrollment active = enrollment("e-1", "stu-1", "c-1", EnrollmentStatus.ACTIVE, BigDecimal.ZERO);
        when(enrollmentRepository.findById("e-1")).thenReturn(Optional.of(active));
        when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(inv -> inv.getArgument(0));

        EnrollmentResponse cancelled = service.cancelEnrollment("e-1", "stu-1", "STUDENT", new CancelEnrollmentRequest("Schedule change"));
        assertThat(cancelled.status()).isEqualTo(EnrollmentStatus.CANCELLED);

        // Re-enrollment reactivates the cancelled row
        when(userServiceClient.validateUser("stu-1")).thenReturn(activeStudent("stu-1"));
        when(courseServiceClient.getCourseSummary("c-1")).thenReturn(course("c-1", "PUBLISHED"));
        when(enrollmentRepository.findByStudentIdAndCourseId("stu-1", "c-1")).thenReturn(Optional.of(active));

        EnrollmentService.EnrollResult reEnrolled = service.enroll("stu-1", new EnrollRequest("c-1"));
        assertThat(reEnrolled.created()).isFalse();
        assertThat(reEnrolled.enrollment().status()).isEqualTo(EnrollmentStatus.ACTIVE);
    }

    @Test
    void cancelBlocksOtherStudentAndStartedProgress() {
        Enrollment started = enrollment("e-2", "stu-1", "c-1", EnrollmentStatus.ACTIVE, new BigDecimal("25.00"));
        when(enrollmentRepository.findById("e-2")).thenReturn(Optional.of(started));

        assertThatThrownBy(() -> service.cancelEnrollment("e-2", "stu-other", "STUDENT", null))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.FORBIDDEN);

        assertThatThrownBy(() -> service.cancelEnrollment("e-2", "stu-1", "STUDENT", null))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.CONFLICT);
    }

    @Test
    void progressRejectsUnverifiedLessonsWhenCatalogPending() {
        Enrollment active = enrollment("e-1", "stu-1", "c-1", EnrollmentStatus.ACTIVE, BigDecimal.ZERO);
        when(enrollmentRepository.findByStudentIdAndCourseId("stu-1", "c-1")).thenReturn(Optional.of(active));
        when(lessonValidationProvider.validateLesson("c-1", "fake-lesson"))
                .thenReturn(new LessonValidationProvider.LessonValidationResult(false, false, 0, "Pending Phase 5"));

        assertThatThrownBy(() -> service.updateLessonProgress("stu-1", "c-1", "fake-lesson", new LessonProgressRequest(true)))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("code", "CONTENT_NOT_READY");
    }

    @Test
    void progressComputesPercentageServerSideWhenLessonValidated() {
        Enrollment active = enrollment("e-1", "stu-1", "c-1", EnrollmentStatus.ACTIVE, BigDecimal.ZERO);
        CourseLessonRegistry l1 = new CourseLessonRegistry(); l1.setLessonId("les-1"); l1.setCourseId("c-1"); l1.setPublished(true); l1.setRequiredForCompletion(true);
        CourseLessonRegistry l2 = new CourseLessonRegistry(); l2.setLessonId("les-2"); l2.setCourseId("c-1"); l2.setPublished(true); l2.setRequiredForCompletion(true);
        CourseLessonRegistry l3 = new CourseLessonRegistry(); l3.setLessonId("les-3"); l3.setCourseId("c-1"); l3.setPublished(true); l3.setRequiredForCompletion(true);
        CourseLessonRegistry l4 = new CourseLessonRegistry(); l4.setLessonId("les-4"); l4.setCourseId("c-1"); l4.setPublished(true); l4.setRequiredForCompletion(true);
        LessonProgress done1 = new LessonProgress(); done1.setLessonId("les-1"); done1.setCompleted(true);

        when(enrollmentRepository.findByStudentIdAndCourseId("stu-1", "c-1")).thenReturn(Optional.of(active));
        when(lessonValidationProvider.validateLesson("c-1", "les-1"))
                .thenReturn(new LessonValidationProvider.LessonValidationResult(true, true, 4, null));
        when(lessonValidationProvider.isContentCatalogReady()).thenReturn(true);
        when(progressRepository.findByEnrollmentIdAndLessonId("e-1", "les-1")).thenReturn(Optional.empty());
        when(progressRepository.saveAndFlush(any(LessonProgress.class))).thenAnswer(inv -> inv.getArgument(0));
        when(lessonRegistryRepository.findByCourseId("c-1")).thenReturn(List.of(l1, l2, l3, l4));
        when(progressRepository.findByEnrollmentIdOrderByUpdatedAtDesc("e-1")).thenReturn(List.of(done1));
        when(enrollmentRepository.saveAndFlush(any(Enrollment.class))).thenAnswer(inv -> inv.getArgument(0));

        ProgressSummaryResponse res = service.updateLessonProgress("stu-1", "c-1", "les-1", new LessonProgressRequest(true));
        assertThat(res.progressPercentage()).isEqualByComparingTo("25.00");
        assertThat(res.completedLessonsCount()).isEqualTo(1);
        assertThat(res.totalLessonsSnapshot()).isEqualTo(4);
        assertThat(res.status()).isEqualTo(EnrollmentStatus.ACTIVE);
    }

    @Test
    void reviewCreationSanitizesHtmlAndQueuesSyncFailure() {
        Enrollment active = enrollment("e-1", "stu-1", "c-1", EnrollmentStatus.ACTIVE, BigDecimal.ZERO);
        when(enrollmentRepository.findByStudentIdAndCourseId("stu-1", "c-1")).thenReturn(Optional.of(active));
        when(reviewRepository.findByCourseIdAndStudentId("c-1", "stu-1")).thenReturn(Optional.empty());
        when(reviewRepository.saveAndFlush(any(CourseReview.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewRepository.countByCourseIdAndActiveTrue("c-1")).thenReturn(1L);
        when(reviewRepository.averageRatingByCourse("c-1")).thenReturn(5.0);
        when(reviewRepository.countDistributionByCourse("c-1")).thenReturn(List.of());
        doThrow(new RuntimeException("course-service down"))
                .when(courseServiceClient).updateRatingSummary(eq("c-1"), any());
        when(syncQueueRepository.findById("c-1")).thenReturn(Optional.empty());

        ReviewResponse res = service.createReview("stu-1", "c-1",
                new ReviewRequest(5, "<script>alert(1)</script>Great course!"));

        assertThat(res.comment()).isEqualTo("alert(1)Great course!");
        verify(syncQueueRepository).save(any(RatingSyncQueue.class));
    }

    @Test
    void reviewRejectsDuplicateAndUnauthorizedEditAndNonOwnerReply() {
        Enrollment active = enrollment("e-1", "stu-1", "c-1", EnrollmentStatus.ACTIVE, BigDecimal.ZERO);
        CourseReview existing = new CourseReview();
        existing.setId("r-1");
        existing.setEnrollment(active);
        existing.setCourseId("c-1");
        existing.setStudentId("stu-1");
        existing.setStudentName("Ada Student");
        existing.setRating(4);
        existing.setActive(true);
        existing.setCreatedAt(Instant.now());
        existing.setUpdatedAt(Instant.now());

        when(enrollmentRepository.findByStudentIdAndCourseId("stu-1", "c-1")).thenReturn(Optional.of(active));
        when(reviewRepository.findByCourseIdAndStudentId("c-1", "stu-1")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.createReview("stu-1", "c-1", new ReviewRequest(5, "Again")))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("code", "DUPLICATE_REVIEW");

        when(reviewRepository.findById("r-1")).thenReturn(Optional.of(existing));
        assertThatThrownBy(() -> service.updateReview("stu-other", "r-1", new ReviewRequest(1, "Hijack")))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.FORBIDDEN);

        when(courseServiceClient.checkOwnership("c-1", "inst-other"))
                .thenReturn(new CourseServiceClient.CourseOwnershipDto("c-1", "inst-other", false));
        assertThatThrownBy(() -> service.replyToReview("inst-other", "INSTRUCTOR", "r-1", new ReviewReplyRequest("Not mine")))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.FORBIDDEN);
    }

    @Test
    void courseStudentsChecksInstructorOwnership() {
        when(courseServiceClient.checkOwnership("c-1", "inst-other"))
                .thenReturn(new CourseServiceClient.CourseOwnershipDto("c-1", "inst-other", false));
        assertThatThrownBy(() -> service.listCourseStudents("c-1", "inst-other", "INSTRUCTOR", null, null, 0, 20, null))
                .isInstanceOf(EnrollmentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.FORBIDDEN);
    }

    @Test
    void courseCompletesOnlyWhenAllRequiredLessonsAndAssessmentsPass() {
        Enrollment active = enrollment("e-1", "stu-1", "c-1", EnrollmentStatus.ACTIVE, BigDecimal.ZERO);
        active.setAssessmentsSynced(true);

        CourseLessonRegistry lReq = new CourseLessonRegistry();
        lReq.setLessonId("l-1"); lReq.setCourseId("c-1"); lReq.setPublished(true); lReq.setRequiredForCompletion(true);
        CourseAssessmentRegistry aReq = new CourseAssessmentRegistry();
        aReq.setAssessmentId("a-1"); aReq.setCourseId("c-1"); aReq.setAssessmentType("ASSIGNMENT");
        aReq.setTitle("Calc"); aReq.setPublished(true); aReq.setRequiredForCompletion(true);
        CourseAssessmentRegistry qOpt = new CourseAssessmentRegistry();
        qOpt.setAssessmentId("q-opt"); qOpt.setCourseId("c-1"); qOpt.setAssessmentType("QUIZ");
        qOpt.setTitle("Bonus"); qOpt.setPublished(true); qOpt.setRequiredForCompletion(false);

        LessonProgress lp = new LessonProgress();
        lp.setLessonId("l-1"); lp.setCompleted(true);

        StudentAssessmentCompletion comp = new StudentAssessmentCompletion();
        comp.setId("sac-1"); comp.setEnrollment(active); comp.setAssessmentId("a-1");
        comp.setAssessmentType("ASSIGNMENT"); comp.setStatus("SUBMITTED"); comp.setPassed(false); comp.setSourceVersion(100L);

        when(enrollmentRepository.findByStudentIdAndCourseId("stu-1", "c-1")).thenReturn(Optional.of(active));
        when(studentAssessmentRepository.findByEnrollmentIdAndAssessmentId("e-1", "a-1")).thenReturn(Optional.of(comp));
        when(studentAssessmentRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(lessonRegistryRepository.findByCourseId("c-1")).thenReturn(List.of(lReq));
        when(progressRepository.findByEnrollmentIdOrderByUpdatedAtDesc("e-1")).thenReturn(List.of(lp));
        when(assessmentRegistryRepository.findByCourseId("c-1")).thenReturn(List.of(aReq, qOpt));
        when(studentAssessmentRepository.findByEnrollmentId("e-1")).thenReturn(List.of(comp));
        when(enrollmentRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(completionRecordRepository.findByEnrollmentId("e-1")).thenReturn(Optional.empty());

        // Stale older version ignored
        service.syncStudentAssessmentStatus("c-1", "stu-1",
                new StudentAssessmentStatusRequest("a-1", "ASSIGNMENT", "GRADED", true, new BigDecimal("90"), 1, 50L, null));
        assertThat(active.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);

        // Failing grade does NOT complete course (1/2 = 50.00%)
        service.syncStudentAssessmentStatus("c-1", "stu-1",
                new StudentAssessmentStatusRequest("a-1", "ASSIGNMENT", "GRADED", false, new BigDecimal("40"), 1, 200L, null));
        assertThat(active.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(active.getProgressPercentage()).isEqualByComparingTo("50.00");

        // Passing grade satisfies 2/2 required (optional quiz ignored) -> COMPLETED!
        service.syncStudentAssessmentStatus("c-1", "stu-1",
                new StudentAssessmentStatusRequest("a-1", "ASSIGNMENT", "GRADED", true, new BigDecimal("88"), 2, 300L, null));
        assertThat(active.getStatus()).isEqualTo(EnrollmentStatus.COMPLETED);
        assertThat(active.getProgressPercentage()).isEqualByComparingTo("100.00");
        assertThat(active.getCompletedAt()).isNotNull();
        verify(completionRecordRepository).saveAndFlush(any());
        verify(completionHistoryRepository).saveAndFlush(any());

        when(lessonValidationProvider.isContentCatalogReady()).thenReturn(true);
        var elig = service.internalCertificateEligibility("stu-1", "c-1");
        assertThat(elig.get("eligibleForCertificate")).isEqualTo(true);
    }

    @Test
    void zeroRequiredActivitiesNeverAutoCompletes() {
        Enrollment active = enrollment("e-1", "stu-1", "c-1", EnrollmentStatus.ACTIVE, BigDecimal.ZERO);
        active.setAssessmentsSynced(true);
        when(enrollmentRepository.findByStudentIdAndCourseId("stu-1", "c-1")).thenReturn(Optional.of(active));
        when(studentAssessmentRepository.findByEnrollmentIdAndAssessmentId("e-1", "q-opt")).thenReturn(Optional.empty());
        when(studentAssessmentRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(lessonRegistryRepository.findByCourseId("c-1")).thenReturn(List.of());
        when(assessmentRegistryRepository.findByCourseId("c-1")).thenReturn(List.of());
        when(studentAssessmentRepository.findByEnrollmentId("e-1")).thenReturn(List.of());
        when(enrollmentRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

        service.syncStudentAssessmentStatus("c-1", "stu-1",
                new StudentAssessmentStatusRequest("q-opt", "QUIZ", "SUBMITTED", true, new BigDecimal("100"), 1, 100L, null));
        assertThat(active.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(active.getProgressPercentage()).isEqualByComparingTo("0.00");
        verify(completionRecordRepository, never()).saveAndFlush(any());
    }
}
