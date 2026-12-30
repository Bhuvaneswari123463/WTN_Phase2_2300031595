package com.learnsphere.enrollment.service.impl;

import com.learnsphere.enrollment.client.CourseServiceClient;
import com.learnsphere.enrollment.client.UserServiceClient;
import com.learnsphere.enrollment.dto.request.CancelEnrollmentRequest;
import com.learnsphere.enrollment.dto.request.EnrollRequest;
import com.learnsphere.enrollment.dto.request.LessonProgressRequest;
import com.learnsphere.enrollment.dto.request.ReviewReplyRequest;
import com.learnsphere.enrollment.dto.request.ReviewRequest;
import com.learnsphere.enrollment.dto.request.StudentAssessmentStatusRequest;
import com.learnsphere.enrollment.dto.request.SyncCourseAssessmentsRequest;
import com.learnsphere.enrollment.dto.request.SyncCourseLessonsRequest;
import com.learnsphere.enrollment.dto.response.EnrollmentResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.AdminEnrollmentStatsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.AssessmentProgressItem;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.CourseEnrollmentStatsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.CourseReviewsPageResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.CourseStudentResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.EnrollmentHistoryResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.EnrollmentStatusResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.InstructorStatsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.LessonProgressItem;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ProgressSummaryResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ResumeLearningResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ReviewResponse;
import com.learnsphere.enrollment.dto.response.PageResponse;
import com.learnsphere.enrollment.entity.CourseAssessmentRegistry;
import com.learnsphere.enrollment.entity.CourseAssessmentSyncState;
import com.learnsphere.enrollment.entity.CourseCompletionHistory;
import com.learnsphere.enrollment.entity.CourseCompletionRecord;
import com.learnsphere.enrollment.entity.CourseLessonRegistry;
import com.learnsphere.enrollment.entity.CourseReview;
import com.learnsphere.enrollment.entity.Enrollment;
import com.learnsphere.enrollment.entity.EnrollmentStatus;
import com.learnsphere.enrollment.entity.EnrollmentStatusHistory;
import com.learnsphere.enrollment.entity.LessonProgress;
import com.learnsphere.enrollment.entity.ReviewReply;
import com.learnsphere.enrollment.entity.StudentAssessmentCompletion;
import com.learnsphere.enrollment.exception.EnrollmentException;
import com.learnsphere.enrollment.mapper.EnrollmentMapper;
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
import com.learnsphere.enrollment.util.TextSanitizer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class EnrollmentServiceImpl implements EnrollmentService {

    private static final Set<String> ENROLLMENT_SORT_FIELDS = Set.of(
            "enrolledAt", "updatedAt", "progressPercentage", "status", "studentName", "courseTitleSnapshot");
    private static final Set<String> REVIEW_SORT_FIELDS = Set.of("createdAt", "updatedAt", "rating");
    private static final String PENDING_CONTENT_NOTE =
            "Lesson catalog validation is pending ContentService implementation (Phase 5).";

    private final EnrollmentRepository enrollmentRepository;
    private final EnrollmentStatusHistoryRepository historyRepository;
    private final LessonProgressRepository progressRepository;
    private final CourseReviewRepository reviewRepository;
    private final ReviewReplyRepository replyRepository;
    private final RatingSyncQueueRepository syncQueueRepository;
    private final CourseLessonRegistryRepository lessonRegistryRepository;
    private final CourseAssessmentRegistryRepository assessmentRegistryRepository;
    private final CourseAssessmentSyncStateRepository assessmentSyncStateRepository;
    private final StudentAssessmentCompletionRepository studentAssessmentRepository;
    private final CourseCompletionRecordRepository completionRecordRepository;
    private final CourseCompletionHistoryRepository completionHistoryRepository;
    private final UserServiceClient userServiceClient;
    private final CourseServiceClient courseServiceClient;
    private final LessonValidationProvider lessonValidationProvider;
    private final RatingSyncCoordinator ratingSyncCoordinator;

    public EnrollmentServiceImpl(
            EnrollmentRepository enrollmentRepository,
            EnrollmentStatusHistoryRepository historyRepository,
            LessonProgressRepository progressRepository,
            CourseReviewRepository reviewRepository,
            ReviewReplyRepository replyRepository,
            RatingSyncQueueRepository syncQueueRepository,
            CourseLessonRegistryRepository lessonRegistryRepository,
            CourseAssessmentRegistryRepository assessmentRegistryRepository,
            CourseAssessmentSyncStateRepository assessmentSyncStateRepository,
            StudentAssessmentCompletionRepository studentAssessmentRepository,
            CourseCompletionRecordRepository completionRecordRepository,
            CourseCompletionHistoryRepository completionHistoryRepository,
            UserServiceClient userServiceClient,
            CourseServiceClient courseServiceClient,
            LessonValidationProvider lessonValidationProvider,
            RatingSyncCoordinator ratingSyncCoordinator
    ) {
        this.enrollmentRepository = enrollmentRepository;
        this.historyRepository = historyRepository;
        this.progressRepository = progressRepository;
        this.reviewRepository = reviewRepository;
        this.replyRepository = replyRepository;
        this.syncQueueRepository = syncQueueRepository;
        this.lessonRegistryRepository = lessonRegistryRepository;
        this.assessmentRegistryRepository = assessmentRegistryRepository;
        this.assessmentSyncStateRepository = assessmentSyncStateRepository;
        this.studentAssessmentRepository = studentAssessmentRepository;
        this.completionRecordRepository = completionRecordRepository;
        this.completionHistoryRepository = completionHistoryRepository;
        this.userServiceClient = userServiceClient;
        this.courseServiceClient = courseServiceClient;
        this.lessonValidationProvider = lessonValidationProvider;
        this.ratingSyncCoordinator = ratingSyncCoordinator;
    }

    // ---------------- Student Enrollments ----------------

    @Override
    @Transactional
    public EnrollResult enroll(String studentId, EnrollRequest request) {
        String courseId = request.courseId().trim();
        UserServiceClient.UserValidationDto student = requireActiveStudent(studentId);
        CourseServiceClient.CourseSummaryDto course = requireCourseSummary(courseId);

        if (!course.exists()) {
            throw new EnrollmentException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Course not found");
        }

        Optional<Enrollment> existingOpt = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (existingOpt.isPresent()) {
            Enrollment existing = existingOpt.get();
            if (existing.getStatus() == EnrollmentStatus.ACTIVE || existing.getStatus() == EnrollmentStatus.COMPLETED) {
                return new EnrollResult(EnrollmentMapper.toResponse(existing), false);
            }
            // Re-enrollment policy: reactivating a CANCELLED enrollment requires the course to still be PUBLISHED.
            if (!"PUBLISHED".equalsIgnoreCase(course.status())) {
                throw new EnrollmentException(HttpStatus.CONFLICT, "COURSE_NOT_PUBLISHED",
                        "Only published courses accept enrollments");
            }
            Instant now = Instant.now();
            existing.setStatus(EnrollmentStatus.ACTIVE);
            existing.setCancelledAt(null);
            existing.setCourseTitleSnapshot(course.title());
            existing.setCourseSlugSnapshot(course.slug());
            existing.setCourseThumbnailSnapshot(course.thumbnailUrl());
            existing.setInstructorNameSnapshot(course.instructorName());
            existing.setStudentName(student.fullName());
            existing.setUpdatedAt(now);
            existing = enrollmentRepository.save(existing);
            recordHistory(existing, EnrollmentStatus.CANCELLED, EnrollmentStatus.ACTIVE,
                    studentId, "STUDENT", "Student re-enrolled in published course");
            return new EnrollResult(EnrollmentMapper.toResponse(existing), false);
        }

        if (!"PUBLISHED".equalsIgnoreCase(course.status())) {
            throw new EnrollmentException(HttpStatus.CONFLICT, "COURSE_NOT_PUBLISHED",
                    "Only published courses can accept new enrollments (current status: " + course.status() + ")");
        }

        Instant now = Instant.now();
        Enrollment enrollment = new Enrollment();
        enrollment.setId(UUID.randomUUID().toString());
        enrollment.setStudentId(studentId);
        enrollment.setStudentName(student.fullName());
        enrollment.setCourseId(course.id());
        enrollment.setCourseTitleSnapshot(course.title());
        enrollment.setCourseSlugSnapshot(course.slug());
        enrollment.setCourseThumbnailSnapshot(course.thumbnailUrl());
        enrollment.setInstructorId(course.instructorId());
        enrollment.setInstructorNameSnapshot(course.instructorName());
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment.setCompletedLessonsCount(0);
        enrollment.setTotalLessonsSnapshot(0);
        enrollment.setProgressPercentage(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        enrollment.setEnrolledAt(now);
        enrollment.setUpdatedAt(now);

        try {
            enrollment = enrollmentRepository.saveAndFlush(enrollment);
            recordHistory(enrollment, null, EnrollmentStatus.ACTIVE,
                    studentId, "STUDENT", "Initial free enrollment");
            return new EnrollResult(EnrollmentMapper.toResponse(enrollment), true);
        } catch (DataIntegrityViolationException ex) {
            // Concurrent duplicate enrollment race: return the winning row idempotently.
            Enrollment concurrent = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId)
                    .orElseThrow(() -> ex);
            return new EnrollResult(EnrollmentMapper.toResponse(concurrent), false);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EnrollmentResponse> listMyCourses(
            String studentId, EnrollmentStatus status, String q, int page, int size, String sort) {
        Sort resolved = parseSort(sort, ENROLLMENT_SORT_FIELDS, "enrolledAt");
        Page<Enrollment> result = enrollmentRepository.searchByStudent(
                studentId, status, blankToNull(q), PageRequest.of(Math.max(0, page), clampSize(size), resolved));
        return toPage(result.map(EnrollmentMapper::toResponse), resolved);
    }

    @Override
    @Transactional(readOnly = true)
    public EnrollmentResponse getEnrollment(String enrollmentId, String actorId, String actorRole) {
        Enrollment e = requireAccessibleEnrollment(enrollmentId, actorId, actorRole);
        return EnrollmentMapper.toResponse(e);
    }

    @Override
    @Transactional(readOnly = true)
    public EnrollmentStatusResponse getCourseStatus(String studentId, String courseId) {
        Optional<Enrollment> existingOpt = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (existingOpt.isPresent()) {
            Enrollment e = existingOpt.get();
            boolean activeOrCompleted = e.getStatus() == EnrollmentStatus.ACTIVE
                    || e.getStatus() == EnrollmentStatus.COMPLETED;
            return new EnrollmentStatusResponse(
                    activeOrCompleted,
                    e.getStatus() == EnrollmentStatus.CANCELLED && isCoursePublishedQuietly(courseId),
                    e.getStatus(),
                    e.getId(),
                    e.getProgressPercentage(),
                    e.getStatus() == EnrollmentStatus.CANCELLED
                            ? "Enrollment was cancelled; you may re-enroll while the course is published."
                            : "Already enrolled"
            );
        }
        CourseServiceClient.CourseSummaryDto course;
        try {
            course = courseServiceClient.getCourseSummary(courseId);
        } catch (RuntimeException ex) {
            return new EnrollmentStatusResponse(false, false, null, null, BigDecimal.ZERO,
                    "Unable to verify course publication status right now.");
        }
        if (course == null || !course.exists()) {
            return new EnrollmentStatusResponse(false, false, null, null, BigDecimal.ZERO, "Course not found");
        }
        boolean published = "PUBLISHED".equalsIgnoreCase(course.status());
        return new EnrollmentStatusResponse(
                false,
                published,
                null,
                null,
                BigDecimal.ZERO,
                published ? "Eligible to enroll for free" : "Only published courses accept new enrollments"
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeLearningResponse resumeLearning(String studentId, String courseId) {
        Enrollment e = requireActiveOrCompletedEnrollment(studentId, courseId);
        boolean ready = lessonValidationProvider.isContentCatalogReady();
        return new ResumeLearningResponse(
                e.getId(),
                e.getCourseId(),
                e.getCourseTitleSnapshot(),
                e.getLastAccessedLessonId(),
                e.getProgressPercentage(),
                ready,
                ready ? "Ready to resume learning" : PENDING_CONTENT_NOTE
        );
    }

    @Override
    @Transactional
    public EnrollmentResponse cancelEnrollment(
            String enrollmentId, String actorId, String actorRole, CancelEnrollmentRequest request) {
        Enrollment e = requireEnrollment(enrollmentId);
        boolean isAdmin = "ADMIN".equals(actorRole);
        if (!isAdmin && !e.getStudentId().equals(actorId)) {
            throw new EnrollmentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You can only cancel your own enrollments");
        }
        if (e.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new EnrollmentException(HttpStatus.CONFLICT, "INVALID_STATE_TRANSITION",
                    "Only ACTIVE enrollments can be cancelled");
        }
        if (!isAdmin && !EnrollmentMapper.canCancel(e)) {
            throw new EnrollmentException(HttpStatus.CONFLICT, "CANCELLATION_NOT_ALLOWED",
                    "Enrollments with recorded learning progress cannot be self-cancelled");
        }
        Instant now = Instant.now();
        EnrollmentStatus prev = e.getStatus();
        e.setStatus(EnrollmentStatus.CANCELLED);
        e.setCancelledAt(now);
        e.setUpdatedAt(now);
        e = enrollmentRepository.save(e);
        String note = request != null && StringUtils.hasText(request.reason())
                ? TextSanitizer.sanitizePlainText(request.reason())
                : "Cancelled by " + actorRole.toLowerCase();
        recordHistory(e, prev, EnrollmentStatus.CANCELLED, actorId, actorRole, note);
        return EnrollmentMapper.toResponse(e);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentHistoryResponse> getHistory(String enrollmentId, String actorId, String actorRole) {
        requireAccessibleEnrollment(enrollmentId, actorId, actorRole);
        return historyRepository.findByEnrollmentIdOrderByCreatedAtDesc(enrollmentId).stream()
                .map(EnrollmentMapper::toHistory)
                .toList();
    }

    // ---------------- Progress Foundation ----------------

    @Override
    @Transactional(readOnly = true)
    public ProgressSummaryResponse getProgressSummary(String studentId, String courseId) {
        Enrollment e = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId)
                .orElseThrow(() -> new EnrollmentException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                        "Enrollment not found for this course"));
        List<LessonProgressItem> items = progressRepository.findByEnrollmentIdOrderByUpdatedAtDesc(e.getId()).stream()
                .map(EnrollmentMapper::toLessonProgress)
                .toList();
        Map<String, StudentAssessmentCompletion> statusByAssessment = studentAssessmentRepository
                .findByEnrollmentId(e.getId()).stream()
                .collect(java.util.stream.Collectors.toMap(StudentAssessmentCompletion::getAssessmentId, x -> x));
        List<AssessmentProgressItem> assessmentItems = assessmentRegistryRepository
                .findByCourseId(courseId).stream()
                .filter(CourseAssessmentRegistry::isPublished)
                .map(reg -> {
                    StudentAssessmentCompletion st = statusByAssessment.get(reg.getAssessmentId());
                    return new AssessmentProgressItem(
                            reg.getAssessmentId(),
                            reg.getAssessmentType(),
                            reg.getTitle(),
                            reg.isRequiredForCompletion(),
                            st != null ? st.getStatus() : "NOT_STARTED",
                            st != null && st.isPassed(),
                            st != null ? st.getScorePercentage() : null,
                            st != null ? st.getBestScorePercentage() : null,
                            st != null ? st.getAttemptCount() : 0,
                            st != null ? st.getPassedAt() : null);
                })
                .toList();
        int totalRequired = e.getTotalLessonsSnapshot() + e.getTotalAssignmentsSnapshot() + e.getTotalQuizzesSnapshot();
        int completedRequired = Math.min(e.getCompletedLessonsCount(), e.getTotalLessonsSnapshot())
                + Math.min(e.getCompletedAssignmentsCount(), e.getTotalAssignmentsSnapshot())
                + Math.min(e.getCompletedQuizzesCount(), e.getTotalQuizzesSnapshot());
        boolean ready = lessonValidationProvider.isContentCatalogReady();
        return new ProgressSummaryResponse(
                e.getId(),
                e.getCourseId(),
                e.getStatus(),
                e.getCompletedLessonsCount(),
                e.getTotalLessonsSnapshot(),
                e.getLessonProgressPercentage() != null ? e.getLessonProgressPercentage() : BigDecimal.ZERO,
                e.getCompletedAssignmentsCount(),
                e.getTotalAssignmentsSnapshot(),
                e.getCompletedQuizzesCount(),
                e.getTotalQuizzesSnapshot(),
                completedRequired,
                totalRequired,
                e.getProgressPercentage(),
                e.isAssessmentsSynced(),
                e.getLastAccessedLessonId(),
                e.getLastAccessedAt(),
                e.getCompletedAt(),
                ready,
                ready ? null : PENDING_CONTENT_NOTE,
                items,
                assessmentItems
        );
    }

    @Override
    @Transactional
    public ProgressSummaryResponse updateLessonProgress(
            String studentId, String courseId, String lessonId, LessonProgressRequest request) {
        Enrollment e = requireActiveOrCompletedEnrollment(studentId, courseId);
        LessonValidationProvider.LessonValidationResult validation =
                lessonValidationProvider.validateLesson(courseId, lessonId);
        if (!validation.catalogReady()) {
            throw new EnrollmentException(HttpStatus.CONFLICT, "CONTENT_NOT_READY", validation.reason());
        }
        if (!validation.validLesson()) {
            throw new EnrollmentException(HttpStatus.BAD_REQUEST, "INVALID_LESSON",
                    validation.reason() != null ? validation.reason() : "Lesson does not belong to this course");
        }

        Instant now = Instant.now();
        LessonProgress lp = progressRepository.findByEnrollmentIdAndLessonId(e.getId(), lessonId)
                .orElseGet(() -> {
                    LessonProgress fresh = new LessonProgress();
                    fresh.setId(UUID.randomUUID().toString());
                    fresh.setEnrollment(e);
                    fresh.setLessonId(lessonId);
                    return fresh;
                });
        boolean completed = Boolean.TRUE.equals(request.completed());
        lp.setCompleted(completed);
        lp.setCompletedAt(completed ? (lp.getCompletedAt() != null ? lp.getCompletedAt() : now) : null);
        lp.setLastAccessedAt(now);
        lp.setUpdatedAt(now);
        progressRepository.saveAndFlush(lp);

        e.setLastAccessedLessonId(lessonId);
        e.setLastAccessedAt(now);
        e.setUpdatedAt(now);
        recalculateCourseProgress(e, now, "LESSON_PROGRESS");

        return getProgressSummary(studentId, courseId);
    }

    // ---------------- Reviews & Ratings ----------------

    @Override
    @Transactional(readOnly = true)
    public CourseReviewsPageResponse listCourseReviews(String courseId, Integer rating, int page, int size, String sort) {
        if (rating != null && (rating < 1 || rating > 5)) {
            throw new EnrollmentException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Rating filter must be between 1 and 5");
        }
        Sort resolved = parseSort(sort, REVIEW_SORT_FIELDS, "createdAt");
        Page<CourseReview> result = reviewRepository.searchByCourse(
                courseId, rating, PageRequest.of(Math.max(0, page), clampSize(size), resolved));
        PageResponse<ReviewResponse> reviews = toPage(
                result.map(r -> EnrollmentMapper.toReview(r, replyRepository.findByReviewId(r.getId()).orElse(null))),
                resolved);
        AggregateRating agg = computeAggregate(courseId);
        return new CourseReviewsPageResponse(courseId, agg.average(), agg.count(), agg.distribution(), reviews);
    }

    @Override
    @Transactional
    public ReviewResponse createReview(String studentId, String courseId, ReviewRequest request) {
        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId)
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE || e.getStatus() == EnrollmentStatus.COMPLETED)
                .orElseThrow(() -> new EnrollmentException(HttpStatus.FORBIDDEN, "NOT_ENROLLED",
                        "Only enrolled students can review this course"));

        Optional<CourseReview> existingOpt = reviewRepository.findByCourseIdAndStudentId(courseId, studentId);
        if (existingOpt.isPresent()) {
            CourseReview existing = existingOpt.get();
            if (existing.isActive()) {
                throw new EnrollmentException(HttpStatus.CONFLICT, "DUPLICATE_REVIEW",
                        "You have already submitted a review for this course");
            }
            // Reactivate soft-deleted review cleanly respecting UNIQUE(course_id, student_id).
            Instant now = Instant.now();
            existing.setRating(request.rating());
            existing.setComment(TextSanitizer.sanitizePlainText(request.comment()));
            existing.setStudentName(enrollment.getStudentName());
            existing.setActive(true);
            existing.setUpdatedAt(now);
            existing = reviewRepository.saveAndFlush(existing);
            recalculateAndSyncRating(courseId);
            return EnrollmentMapper.toReview(existing, replyRepository.findByReviewId(existing.getId()).orElse(null));
        }

        Instant now = Instant.now();
        CourseReview review = new CourseReview();
        review.setId(UUID.randomUUID().toString());
        review.setEnrollment(enrollment);
        review.setCourseId(courseId);
        review.setStudentId(studentId);
        review.setStudentName(enrollment.getStudentName());
        review.setRating(request.rating());
        review.setComment(TextSanitizer.sanitizePlainText(request.comment()));
        review.setActive(true);
        review.setCreatedAt(now);
        review.setUpdatedAt(now);
        review = reviewRepository.saveAndFlush(review);

        recalculateAndSyncRating(courseId);
        return EnrollmentMapper.toReview(review, null);
    }

    @Override
    @Transactional
    public ReviewResponse updateReview(String studentId, String reviewId, ReviewRequest request) {
        CourseReview review = requireActiveReview(reviewId);
        if (!review.getStudentId().equals(studentId)) {
            throw new EnrollmentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You can only edit your own reviews");
        }
        review.setRating(request.rating());
        review.setComment(TextSanitizer.sanitizePlainText(request.comment()));
        review.setUpdatedAt(Instant.now());
        review = reviewRepository.saveAndFlush(review);

        recalculateAndSyncRating(review.getCourseId());
        return EnrollmentMapper.toReview(review, replyRepository.findByReviewId(review.getId()).orElse(null));
    }

    @Override
    @Transactional
    public void deleteReview(String reviewId, String actorId, String actorRole) {
        CourseReview review = requireActiveReview(reviewId);
        if (!"ADMIN".equals(actorRole) && !review.getStudentId().equals(actorId)) {
            throw new EnrollmentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You do not have permission to delete this review");
        }
        review.setActive(false);
        review.setUpdatedAt(Instant.now());
        reviewRepository.saveAndFlush(review);
        recalculateAndSyncRating(review.getCourseId());
    }

    @Override
    @Transactional
    public ReviewResponse replyToReview(String instructorId, String actorRole, String reviewId, ReviewReplyRequest request) {
        CourseReview review = requireActiveReview(reviewId);
        requireCourseOwnership(review.getCourseId(), instructorId, actorRole);

        String sanitized = TextSanitizer.sanitizePlainText(request.replyText());
        if (!StringUtils.hasText(sanitized)) {
            throw new EnrollmentException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Reply text cannot be blank");
        }

        String instructorName = review.getEnrollment().getInstructorNameSnapshot();
        Instant now = Instant.now();
        ReviewReply reply = replyRepository.findByReviewId(review.getId()).orElseGet(() -> {
            ReviewReply r = new ReviewReply();
            r.setId(UUID.randomUUID().toString());
            r.setReview(review);
            r.setCreatedAt(now);
            return r;
        });
        reply.setInstructorId(instructorId);
        reply.setInstructorName(instructorName);
        reply.setReplyText(sanitized);
        reply.setUpdatedAt(now);
        reply = replyRepository.saveAndFlush(reply);
        return EnrollmentMapper.toReview(review, reply);
    }

    // ---------------- Instructor ----------------

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CourseStudentResponse> listCourseStudents(
            String courseId, String actorId, String actorRole,
            EnrollmentStatus status, String q, int page, int size, String sort) {
        requireCourseOwnership(courseId, actorId, actorRole);
        Sort resolved = parseSort(sort, ENROLLMENT_SORT_FIELDS, "enrolledAt");
        Page<Enrollment> result = enrollmentRepository.searchByCourse(
                courseId, status, blankToNull(q), PageRequest.of(Math.max(0, page), clampSize(size), resolved));
        return toPage(result.map(EnrollmentMapper::toCourseStudent), resolved);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseEnrollmentStatsResponse getCourseStatistics(String courseId, String actorId, String actorRole) {
        requireCourseOwnership(courseId, actorId, actorRole);
        long total = enrollmentRepository.countByCourseId(courseId);
        long active = enrollmentRepository.countByCourseIdAndStatus(courseId, EnrollmentStatus.ACTIVE);
        long completed = enrollmentRepository.countByCourseIdAndStatus(courseId, EnrollmentStatus.COMPLETED);
        long cancelled = enrollmentRepository.countByCourseIdAndStatus(courseId, EnrollmentStatus.CANCELLED);
        BigDecimal avgProg = BigDecimal.valueOf(enrollmentRepository.averageProgressByCourse(courseId))
                .setScale(2, RoundingMode.HALF_UP);
        AggregateRating agg = computeAggregate(courseId);
        return new CourseEnrollmentStatsResponse(
                courseId, total, active, completed, cancelled, avgProg, agg.average(), agg.count());
    }

    @Override
    @Transactional(readOnly = true)
    public InstructorStatsResponse getInstructorStatistics(String instructorId) {
        return new InstructorStatsResponse(
                enrollmentRepository.countByInstructorId(instructorId),
                enrollmentRepository.countByInstructorIdAndStatus(instructorId, EnrollmentStatus.ACTIVE),
                enrollmentRepository.countByInstructorIdAndStatus(instructorId, EnrollmentStatus.COMPLETED),
                enrollmentRepository.countByInstructorIdAndStatus(instructorId, EnrollmentStatus.CANCELLED)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> listInstructorReviews(
            String instructorId, String courseId, Integer rating, int page, int size) {
        if (StringUtils.hasText(courseId)) {
            requireCourseOwnership(courseId.trim(), instructorId, "INSTRUCTOR");
        }
        Sort resolved = Sort.by(Sort.Direction.DESC, "createdAt");
        Page<CourseReview> result = reviewRepository.searchByInstructor(
                instructorId, blankToNull(courseId), rating,
                PageRequest.of(Math.max(0, page), clampSize(size), resolved));
        return toPage(
                result.map(r -> EnrollmentMapper.toReview(r, replyRepository.findByReviewId(r.getId()).orElse(null))),
                resolved);
    }

    // ---------------- Admin ----------------

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EnrollmentResponse> listAdminEnrollments(
            EnrollmentStatus status, String q, int page, int size, String sort) {
        Sort resolved = parseSort(sort, ENROLLMENT_SORT_FIELDS, "enrolledAt");
        Page<Enrollment> result = enrollmentRepository.searchAdmin(
                status, blankToNull(q), PageRequest.of(Math.max(0, page), clampSize(size), resolved));
        return toPage(result.map(EnrollmentMapper::toResponse), resolved);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminEnrollmentStatsResponse getAdminStatistics() {
        return new AdminEnrollmentStatsResponse(
                enrollmentRepository.count(),
                enrollmentRepository.countByStatus(EnrollmentStatus.ACTIVE),
                enrollmentRepository.countByStatus(EnrollmentStatus.COMPLETED),
                enrollmentRepository.countByStatus(EnrollmentStatus.CANCELLED),
                reviewRepository.countByActiveTrue(),
                syncQueueRepository.count()
        );
    }

    // ---------------- Internal ----------------

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> internalCheckEnrollment(String studentId, String courseId) {
        Optional<Enrollment> opt = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (opt.isEmpty()) {
            return Map.of("enrolled", false, "enrollmentId", "", "status", "");
        }
        Enrollment e = opt.get();
        boolean enrolled = e.getStatus() == EnrollmentStatus.ACTIVE || e.getStatus() == EnrollmentStatus.COMPLETED;
        return Map.of("enrolled", enrolled, "enrollmentId", e.getId(), "status", e.getStatus().name());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> internalAccessCheck(String studentId, String courseId) {
        Optional<Enrollment> opt = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (opt.isEmpty()) {
            return Map.of("hasAccess", false, "status", "", "enrollmentId", "");
        }
        Enrollment e = opt.get();
        boolean hasAccess = e.getStatus() == EnrollmentStatus.ACTIVE || e.getStatus() == EnrollmentStatus.COMPLETED;
        return Map.of("hasAccess", hasAccess, "status", e.getStatus().name(), "enrollmentId", e.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> internalSummary(String studentId, String courseId) {
        Optional<Enrollment> opt = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (opt.isEmpty()) {
            return Map.of("exists", false);
        }
        Enrollment e = opt.get();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("exists", true);
        out.put("enrollmentId", e.getId());
        out.put("status", e.getStatus().name());
        out.put("enrolledAt", e.getEnrolledAt().toString());
        out.put("completedAt", e.getCompletedAt() != null ? e.getCompletedAt().toString() : null);
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> internalProgressSummary(String studentId, String courseId) {
        Optional<Enrollment> opt = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (opt.isEmpty()) {
            return Map.of("exists", false, "completed", false, "progressPercentage", 0);
        }
        Enrollment e = opt.get();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("exists", true);
        out.put("enrollmentId", e.getId());
        out.put("status", e.getStatus().name());
        out.put("completed", e.getStatus() == EnrollmentStatus.COMPLETED);
        out.put("progressPercentage", e.getProgressPercentage());
        out.put("completedLessonsCount", e.getCompletedLessonsCount());
        out.put("totalLessons", e.getTotalLessonsSnapshot());
        out.put("contentValidated", lessonValidationProvider.isContentCatalogReady());
        out.put("completedAt", e.getCompletedAt() != null ? e.getCompletedAt().toString() : null);
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> internalAssessmentEligibility(String studentId, String courseId) {
        Optional<Enrollment> opt = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (opt.isEmpty()) {
            return Map.of("eligible", false, "reason", "Student is not enrolled in this course");
        }
        Enrollment e = opt.get();
        boolean eligible = e.getStatus() == EnrollmentStatus.ACTIVE || e.getStatus() == EnrollmentStatus.COMPLETED;
        return Map.of(
                "eligible", eligible,
                "enrollmentId", e.getId(),
                "reason", eligible ? "Student is actively enrolled" : "Enrollment is cancelled"
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> internalCertificateEligibility(String studentId, String courseId) {
        Optional<Enrollment> opt = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (opt.isEmpty()) {
            return Map.of(
                    "lessonRequirementMet", false,
                    "assessmentRequirementVerified", false,
                    "eligibleForCertificate", false,
                    "reason", "Student is not enrolled in this course"
            );
        }
        Enrollment e = opt.get();
        boolean lessonReady = lessonValidationProvider.isContentCatalogReady();
        boolean lessonsDone = lessonReady && e.getTotalLessonsSnapshot() > 0
                && e.getCompletedLessonsCount() >= e.getTotalLessonsSnapshot();
        int totalReqAssess = e.getTotalAssignmentsSnapshot() + e.getTotalQuizzesSnapshot();
        int compReqAssess = e.getCompletedAssignmentsCount() + e.getCompletedQuizzesCount();
        boolean assessmentsDone = e.isAssessmentsSynced() && compReqAssess >= totalReqAssess;
        int totalAll = e.getTotalLessonsSnapshot() + totalReqAssess;
        boolean eligible = e.getStatus() == EnrollmentStatus.COMPLETED
                && totalAll > 0 && lessonsDone && assessmentsDone;
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("enrollmentId", e.getId());
        resp.put("status", e.getStatus().name());
        resp.put("lessonRequirementMet", lessonsDone);
        resp.put("completedLessons", e.getCompletedLessonsCount());
        resp.put("totalRequiredLessons", e.getTotalLessonsSnapshot());
        resp.put("completedAssignments", e.getCompletedAssignmentsCount());
        resp.put("totalRequiredAssignments", e.getTotalAssignmentsSnapshot());
        resp.put("completedQuizzes", e.getCompletedQuizzesCount());
        resp.put("totalRequiredQuizzes", e.getTotalQuizzesSnapshot());
        resp.put("assessmentRequirementVerified", assessmentsDone);
        resp.put("progressPercentage", e.getProgressPercentage());
        resp.put("completedAt", e.getCompletedAt() != null ? e.getCompletedAt().toString() : null);
        resp.put("eligibleForCertificate", eligible);
        resp.put("reason", eligible
                ? "All required lessons and assessments completed — eligible for CertificateService (Phase 7)"
                : "Complete all required published lessons, assignments, and quizzes first");
        return resp;
    }

    @Override
    @Transactional
    public void syncCourseLessons(String courseId, SyncCourseLessonsRequest request) {
        lessonRegistryRepository.deleteByCourseId(courseId);
        lessonRegistryRepository.flush();
        Instant now = Instant.now();
        for (SyncCourseLessonsRequest.LessonEntry item : request.lessons()) {
            CourseLessonRegistry entry = new CourseLessonRegistry();
            entry.setLessonId(item.lessonId().trim());
            entry.setCourseId(courseId);
            entry.setRequiredForCompletion(item.requiredForCompletion());
            entry.setPublished(item.published());
            entry.setUpdatedAt(now);
            lessonRegistryRepository.save(entry);
        }
        lessonRegistryRepository.flush();
        Instant recalcNow = Instant.now();
        for (Enrollment enr : enrollmentRepository.findByCourseIdAndStatusIn(
                courseId, List.of(EnrollmentStatus.ACTIVE, EnrollmentStatus.COMPLETED))) {
            recalculateCourseProgress(enr, recalcNow, "LESSON_REGISTRY_SYNC");
        }
    }

    @Override
    @Transactional
    public void syncCourseAssessments(String courseId, SyncCourseAssessmentsRequest request) {
        Instant now = Instant.now();
        assessmentRegistryRepository.deleteByCourseId(courseId);
        assessmentRegistryRepository.flush();
        for (SyncCourseAssessmentsRequest.AssessmentEntry item : request.assessments()) {
            CourseAssessmentRegistry reg = new CourseAssessmentRegistry();
            reg.setAssessmentId(item.assessmentId().trim());
            reg.setCourseId(courseId);
            reg.setAssessmentType(item.assessmentType().trim().toUpperCase());
            reg.setTitle(TextSanitizer.sanitizePlainText(item.title()));
            reg.setRequiredForCompletion(item.requiredForCompletion());
            reg.setPublished(item.published());
            reg.setVersionNumber(Math.max(1, item.versionNumber()));
            reg.setUpdatedAt(now);
            assessmentRegistryRepository.save(reg);
        }
        assessmentRegistryRepository.flush();

        CourseAssessmentSyncState state = assessmentSyncStateRepository.findById(courseId).orElseGet(() -> {
            CourseAssessmentSyncState s = new CourseAssessmentSyncState();
            s.setCourseId(courseId);
            return s;
        });
        int nextVer = Math.max(state.getCurriculumVersion(), Math.max(1, request.curriculumVersion()));
        state.setCurriculumVersion(nextVer);
        state.setSyncedAt(now);
        assessmentSyncStateRepository.saveAndFlush(state);

        for (Enrollment enr : enrollmentRepository.findByCourseIdAndStatusIn(
                courseId, List.of(EnrollmentStatus.ACTIVE, EnrollmentStatus.COMPLETED))) {
            enr.setCurriculumVersion(nextVer);
            enr.setAssessmentsSynced(true);
            recalculateCourseProgress(enr, now, "ASSESSMENT_REGISTRY_SYNC");
        }
    }

    @Override
    @Transactional
    public void syncStudentAssessmentStatus(
            String courseId, String studentId, StudentAssessmentStatusRequest request) {
        Optional<Enrollment> opt = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (opt.isEmpty()) {
            return;
        }
        Enrollment enr = opt.get();
        Instant now = Instant.now();
        StudentAssessmentCompletion comp = studentAssessmentRepository
                .findByEnrollmentIdAndAssessmentId(enr.getId(), request.assessmentId().trim())
                .orElseGet(() -> {
                    StudentAssessmentCompletion fresh = new StudentAssessmentCompletion();
                    fresh.setId(UUID.randomUUID().toString());
                    fresh.setEnrollment(enr);
                    fresh.setStudentId(studentId);
                    fresh.setCourseId(courseId);
                    fresh.setAssessmentId(request.assessmentId().trim());
                    fresh.setAssessmentType(request.assessmentType().trim().toUpperCase());
                    return fresh;
                });
        // Stale update protection: ignore older sourceVersion events
        if (comp.getSourceVersion() > 0 && request.sourceVersion() > 0 && request.sourceVersion() < comp.getSourceVersion()) {
            return;
        }
        comp.setAssessmentType(request.assessmentType().trim().toUpperCase());
        comp.setStatus(request.status().trim().toUpperCase());
        boolean newlyPassed = comp.isPassed() || request.passed();
        comp.setPassed(newlyPassed);
        comp.setScorePercentage(request.scorePercentage());
        if (request.scorePercentage() != null && (comp.getBestScorePercentage() == null
                || request.scorePercentage().compareTo(comp.getBestScorePercentage()) > 0)) {
            comp.setBestScorePercentage(request.scorePercentage());
        }
        comp.setAttemptCount(Math.max(comp.getAttemptCount(), request.attemptCount()));
        comp.setSourceVersion(request.sourceVersion());
        if (newlyPassed && comp.getPassedAt() == null) {
            comp.setPassedAt(StringUtils.hasText(request.passedAt()) ? Instant.parse(request.passedAt()) : now);
        }
        comp.setUpdatedAt(now);
        studentAssessmentRepository.saveAndFlush(comp);

        recalculateCourseProgress(enr, now, "ASSESSMENT_STATUS_SYNC");
    }

    /**
     * Authoritative Phase 6C server-side progress & completion formula:
     *   totalRequired     = requiredPublishedLessons + requiredPublishedAssignments + requiredPublishedQuizzes
     *   completedRequired = completedRequiredLessons + passedRequiredAssignments   + passedRequiredQuizzes
     *   overallProgress % = totalRequired == 0 ? 0.00 : round2(min(completed, total) * 100 / total)
     * Zero required activities never auto-complete. Optional activities never affect progress.
     */
    private void recalculateCourseProgress(Enrollment e, Instant now, String source) {
        String courseId = e.getCourseId();

        Set<String> reqLessonIds = lessonRegistryRepository.findByCourseId(courseId).stream()
                .filter(l -> l.isPublished() && l.isRequiredForCompletion())
                .map(CourseLessonRegistry::getLessonId)
                .collect(java.util.stream.Collectors.toSet());
        int totalLessons = reqLessonIds.size();
        int compLessons = totalLessons == 0 ? 0
                : (int) progressRepository.findByEnrollmentIdOrderByUpdatedAtDesc(e.getId()).stream()
                        .filter(p -> p.isCompleted() && reqLessonIds.contains(p.getLessonId()))
                        .count();
        BigDecimal lessonPct = totalLessons == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(Math.min(compLessons, totalLessons) * 100.0 / totalLessons)
                        .setScale(2, RoundingMode.HALF_UP);

        List<CourseAssessmentRegistry> reqAssess = assessmentRegistryRepository.findByCourseId(courseId).stream()
                .filter(a -> a.isPublished() && a.isRequiredForCompletion())
                .toList();
        Set<String> reqAssignmentIds = reqAssess.stream()
                .filter(a -> "ASSIGNMENT".equals(a.getAssessmentType()))
                .map(CourseAssessmentRegistry::getAssessmentId)
                .collect(java.util.stream.Collectors.toSet());
        Set<String> reqQuizIds = reqAssess.stream()
                .filter(a -> "QUIZ".equals(a.getAssessmentType()))
                .map(CourseAssessmentRegistry::getAssessmentId)
                .collect(java.util.stream.Collectors.toSet());

        List<StudentAssessmentCompletion> myPassed = studentAssessmentRepository.findByEnrollmentId(e.getId()).stream()
                .filter(StudentAssessmentCompletion::isPassed)
                .toList();
        int compAssignments = (int) myPassed.stream()
                .filter(c -> reqAssignmentIds.contains(c.getAssessmentId())).count();
        int compQuizzes = (int) myPassed.stream()
                .filter(c -> reqQuizIds.contains(c.getAssessmentId())).count();

        int totalAssignments = reqAssignmentIds.size();
        int totalQuizzes = reqQuizIds.size();
        int totalRequired = totalLessons + totalAssignments + totalQuizzes;
        int completedRequired = Math.min(compLessons, totalLessons)
                + Math.min(compAssignments, totalAssignments)
                + Math.min(compQuizzes, totalQuizzes);

        BigDecimal overallPct = totalRequired == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(Math.min(completedRequired, totalRequired) * 100.0 / totalRequired)
                        .setScale(2, RoundingMode.HALF_UP);

        e.setCompletedLessonsCount(Math.min(compLessons, totalLessons));
        e.setTotalLessonsSnapshot(totalLessons);
        e.setLessonProgressPercentage(lessonPct);
        e.setCompletedAssignmentsCount(Math.min(compAssignments, totalAssignments));
        e.setTotalAssignmentsSnapshot(totalAssignments);
        e.setCompletedQuizzesCount(Math.min(compQuizzes, totalQuizzes));
        e.setTotalQuizzesSnapshot(totalQuizzes);
        e.setProgressPercentage(overallPct);
        if (assessmentSyncStateRepository.existsById(courseId)) {
            e.setAssessmentsSynced(true);
        }
        e.setUpdatedAt(now);

        boolean allSatisfied = totalRequired > 0
                && completedRequired >= totalRequired
                && e.isAssessmentsSynced();

        if (allSatisfied && e.getStatus() == EnrollmentStatus.ACTIVE) {
            EnrollmentStatus prev = e.getStatus();
            e.setStatus(EnrollmentStatus.COMPLETED);
            e.setCompletedAt(now);
            enrollmentRepository.saveAndFlush(e);
            recordHistory(e, prev, EnrollmentStatus.COMPLETED, e.getStudentId(), "SYSTEM",
                    "Completed all " + totalRequired + " required activities (" + totalLessons + " lessons, "
                            + totalAssignments + " assignments, " + totalQuizzes + " quizzes)");

            if (completionRecordRepository.findByEnrollmentId(e.getId()).isEmpty()) {
                CourseCompletionRecord rec = new CourseCompletionRecord();
                rec.setId(UUID.randomUUID().toString());
                rec.setEnrollment(e);
                rec.setStudentId(e.getStudentId());
                rec.setCourseId(courseId);
                rec.setCompletedLessonsCount(e.getCompletedLessonsCount());
                rec.setTotalLessonsCount(e.getTotalLessonsSnapshot());
                rec.setCompletionSource("PHASE6_" + source);
                rec.setCompletedAt(now);
                completionRecordRepository.saveAndFlush(rec);
            }

            CourseCompletionHistory hist = new CourseCompletionHistory();
            hist.setId(UUID.randomUUID().toString());
            hist.setEnrollment(e);
            hist.setStudentId(e.getStudentId());
            hist.setCourseId(courseId);
            hist.setEventType("COURSE_COMPLETED");
            hist.setSnapshotJson("{\"lessons\":" + totalLessons + ",\"assignments\":" + totalAssignments
                    + ",\"quizzes\":" + totalQuizzes + ",\"progress\":100.00,\"curriculumVersion\":"
                    + e.getCurriculumVersion() + "}");
            hist.setCreatedAt(now);
            completionHistoryRepository.saveAndFlush(hist);
        } else {
            enrollmentRepository.saveAndFlush(e);
        }
    }

    // ---------------- Helpers ----------------

    private UserServiceClient.UserValidationDto requireActiveStudent(String userId) {
        UserServiceClient.UserValidationDto v;
        try {
            v = userServiceClient.validateUser(userId);
        } catch (RuntimeException ex) {
            throw new EnrollmentException(HttpStatus.SERVICE_UNAVAILABLE, "DOWNSTREAM_UNAVAILABLE",
                    "Unable to verify student status with UserService");
        }
        if (v == null || !v.valid()) {
            throw new EnrollmentException(HttpStatus.FORBIDDEN, "ACCOUNT_NOT_ACTIVE",
                    "Your account is not active and cannot enroll in courses");
        }
        if (!"STUDENT".equalsIgnoreCase(v.role())) {
            throw new EnrollmentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Only STUDENT accounts can enroll in courses");
        }
        return v;
    }

    private CourseServiceClient.CourseSummaryDto requireCourseSummary(String courseId) {
        try {
            CourseServiceClient.CourseSummaryDto summary = courseServiceClient.getCourseSummary(courseId);
            if (summary == null) {
                throw new EnrollmentException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Course not found");
            }
            return summary;
        } catch (EnrollmentException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new EnrollmentException(HttpStatus.SERVICE_UNAVAILABLE, "DOWNSTREAM_UNAVAILABLE",
                    "Unable to verify course details with CourseService");
        }
    }

    private boolean isCoursePublishedQuietly(String courseId) {
        try {
            CourseServiceClient.CourseSummaryDto s = courseServiceClient.getCourseSummary(courseId);
            return s != null && s.exists() && "PUBLISHED".equalsIgnoreCase(s.status());
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private void requireCourseOwnership(String courseId, String actorId, String actorRole) {
        if ("ADMIN".equals(actorRole)) {
            return;
        }
        CourseServiceClient.CourseOwnershipDto dto;
        try {
            dto = courseServiceClient.checkOwnership(courseId, actorId);
        } catch (RuntimeException ex) {
            throw new EnrollmentException(HttpStatus.SERVICE_UNAVAILABLE, "DOWNSTREAM_UNAVAILABLE",
                    "Unable to verify course ownership with CourseService");
        }
        if (dto == null || !dto.owner()) {
            throw new EnrollmentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You do not have permission to access this course's enrollment or review records");
        }
    }

    private Enrollment requireEnrollment(String id) {
        return enrollmentRepository.findById(id)
                .orElseThrow(() -> new EnrollmentException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                        "Enrollment not found"));
    }

    private Enrollment requireAccessibleEnrollment(String enrollmentId, String actorId, String actorRole) {
        Enrollment e = requireEnrollment(enrollmentId);
        if ("ADMIN".equals(actorRole) || e.getStudentId().equals(actorId) || e.getInstructorId().equals(actorId)) {
            return e;
        }
        throw new EnrollmentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                "You do not have permission to view this enrollment");
    }

    private Enrollment requireActiveOrCompletedEnrollment(String studentId, String courseId) {
        return enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId)
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE || e.getStatus() == EnrollmentStatus.COMPLETED)
                .orElseThrow(() -> new EnrollmentException(HttpStatus.FORBIDDEN, "NOT_ENROLLED",
                        "Active enrollment required to access this course"));
    }

    private CourseReview requireActiveReview(String reviewId) {
        return reviewRepository.findById(reviewId)
                .filter(CourseReview::isActive)
                .orElseThrow(() -> new EnrollmentException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                        "Review not found"));
    }

    private void recordHistory(
            Enrollment e, EnrollmentStatus from, EnrollmentStatus to, String actorId, String role, String note) {
        EnrollmentStatusHistory h = new EnrollmentStatusHistory();
        h.setId(UUID.randomUUID().toString());
        h.setEnrollment(e);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setActorId(actorId);
        h.setActorRole(role);
        h.setNote(note);
        h.setCreatedAt(Instant.now());
        historyRepository.save(h);
    }

    private record AggregateRating(BigDecimal average, long count, Map<Integer, Long> distribution) {
    }

    private AggregateRating computeAggregate(String courseId) {
        long count = reviewRepository.countByCourseIdAndActiveTrue(courseId);
        BigDecimal avg = count == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(reviewRepository.averageRatingByCourse(courseId)).setScale(2, RoundingMode.HALF_UP);
        Map<Integer, Long> dist = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            dist.put(star, 0L);
        }
        for (Object[] row : reviewRepository.countDistributionByCourse(courseId)) {
            int star = ((Number) row[0]).intValue();
            long c = ((Number) row[1]).longValue();
            dist.put(star, c);
        }
        return new AggregateRating(avg, count, dist);
    }

    private void recalculateAndSyncRating(String courseId) {
        AggregateRating agg = computeAggregate(courseId);
        ratingSyncCoordinator.syncOrEnqueue(courseId, agg.average(), (int) agg.count());
    }

    private String blankToNull(String val) {
        return StringUtils.hasText(val) ? val.trim() : null;
    }

    private int clampSize(int size) {
        return Math.min(Math.max(1, size), 100);
    }

    private Sort parseSort(String sort, Set<String> allowed, String defaultField) {
        if (!StringUtils.hasText(sort)) {
            return Sort.by(Sort.Direction.DESC, defaultField);
        }
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        if (!allowed.contains(field)) {
            field = defaultField;
        }
        Sort.Direction dir = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return Sort.by(dir, field);
    }

    private <T> PageResponse<T> toPage(Page<T> p, Sort sort) {
        return new PageResponse<>(
                p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(),
                p.getTotalPages(), p.isFirst(), p.isLast(), sort.toString());
    }
}
