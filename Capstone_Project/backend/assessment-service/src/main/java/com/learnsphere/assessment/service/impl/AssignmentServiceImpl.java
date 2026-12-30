package com.learnsphere.assessment.service.impl;

import com.learnsphere.assessment.client.CourseServiceClient;
import com.learnsphere.assessment.client.EnrollmentServiceClient;
import com.learnsphere.assessment.client.UserServiceClient;
import com.learnsphere.assessment.dto.request.AssessmentRequests.AssignmentRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.GradeSubmissionRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.RequestRevisionRequest;
import com.learnsphere.assessment.dto.response.AssessmentResponses.AssignmentResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.AssignmentStatisticsResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.CourseAssessmentAnalyticsResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.FileAttachmentResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.GradeRecordResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.InstructorAssessmentStatsResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.MyAssignmentSummaryResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.PageResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.SubmissionHistoryResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.SubmissionResponse;
import com.learnsphere.assessment.entity.AssessmentEnums.AssessmentStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.FileScope;
import com.learnsphere.assessment.entity.AssessmentEnums.SubmissionStatus;
import com.learnsphere.assessment.entity.AssessmentFile;
import com.learnsphere.assessment.entity.Assignment;
import com.learnsphere.assessment.entity.AssignmentAttachment;
import com.learnsphere.assessment.entity.AssignmentSubmission;
import com.learnsphere.assessment.entity.SubmissionAttachment;
import com.learnsphere.assessment.entity.SubmissionGrade;
import com.learnsphere.assessment.entity.SubmissionHistory;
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
import com.learnsphere.assessment.service.AssignmentService;
import com.learnsphere.assessment.service.AssessmentStorageService;
import com.learnsphere.assessment.service.AssessmentSyncCoordinator;
import com.learnsphere.assessment.util.TextSanitizer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AssignmentServiceImpl implements AssignmentService {

    private static final Set<String> VALID_FORMATS = Set.of("PDF", "DOCX", "TXT", "JAVA", "ZIP", "PNG", "JPEG");

    private final AssignmentRepository assignmentRepository;
    private final AssignmentAttachmentRepository assignmentAttachmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final SubmissionAttachmentRepository submissionAttachmentRepository;
    private final SubmissionGradeRepository gradeRepository;
    private final SubmissionHistoryRepository historyRepository;
    private final AssessmentFileRepository fileRepository;
    private final QuizRepository quizRepository;
    private final AssessmentSyncQueueRepository syncQueueRepository;
    private final AssessmentStorageService storageService;
    private final AssessmentSyncCoordinator syncCoordinator;
    private final CourseServiceClient courseClient;
    private final EnrollmentServiceClient enrollmentClient;
    private final UserServiceClient userClient;

    public AssignmentServiceImpl(
            AssignmentRepository assignmentRepository,
            AssignmentAttachmentRepository assignmentAttachmentRepository,
            AssignmentSubmissionRepository submissionRepository,
            SubmissionAttachmentRepository submissionAttachmentRepository,
            SubmissionGradeRepository gradeRepository,
            SubmissionHistoryRepository historyRepository,
            AssessmentFileRepository fileRepository,
            QuizRepository quizRepository,
            AssessmentSyncQueueRepository syncQueueRepository,
            AssessmentStorageService storageService,
            AssessmentSyncCoordinator syncCoordinator,
            CourseServiceClient courseClient,
            EnrollmentServiceClient enrollmentClient,
            UserServiceClient userClient) {
        this.assignmentRepository = assignmentRepository;
        this.assignmentAttachmentRepository = assignmentAttachmentRepository;
        this.submissionRepository = submissionRepository;
        this.submissionAttachmentRepository = submissionAttachmentRepository;
        this.gradeRepository = gradeRepository;
        this.historyRepository = historyRepository;
        this.fileRepository = fileRepository;
        this.quizRepository = quizRepository;
        this.syncQueueRepository = syncQueueRepository;
        this.storageService = storageService;
        this.syncCoordinator = syncCoordinator;
        this.courseClient = courseClient;
        this.enrollmentClient = enrollmentClient;
        this.userClient = userClient;
    }

    @Override
    @Transactional
    public AssignmentResponse createAssignment(String actorId, String actorRole, AssignmentRequest request) {
        String courseId = request.courseId().trim();
        CourseServiceClient.CourseSummaryDto course = requireCourseExists(courseId);
        requireCourseOwnership(courseId, actorId, actorRole);
        validateSectionIfPresent(courseId, request.sectionId());
        validateMarks(request.maxMarks(), request.passingMarks());

        Instant now = Instant.now();
        Assignment a = new Assignment();
        a.setId(UUID.randomUUID().toString());
        a.setCourseId(courseId);
        a.setSectionId(blankToNull(request.sectionId()));
        a.setInstructorId("ADMIN".equals(actorRole) ? course.instructorId() : actorId);
        a.setTitle(TextSanitizer.sanitizePlainText(request.title()));
        a.setDescription(TextSanitizer.sanitizePlainText(request.description()));
        a.setInstructions(TextSanitizer.sanitizePlainText(request.instructions()));
        a.setMaxMarks(scale2(request.maxMarks()));
        a.setPassingMarks(scale2(request.passingMarks()));
        a.setDueAt(request.dueAt());
        a.setLateSubmissionAllowed(Boolean.TRUE.equals(request.lateSubmissionAllowed()));
        a.setRequiredForCompletion(request.requiredForCompletion() == null || request.requiredForCompletion());
        a.setAllowedFormats(normalizeAllowedFormats(request.allowedFormats()));
        a.setMaxAttempts(request.maxAttempts() == null ? 3 : request.maxAttempts());
        a.setStatus(AssessmentStatus.DRAFT);
        a.setVersionNumber(1);
        a.setCreatedAt(now);
        a.setUpdatedAt(now);
        return toAssignmentResponse(assignmentRepository.saveAndFlush(a));
    }

    @Override
    @Transactional
    public AssignmentResponse updateAssignment(String assignmentId, String actorId, String actorRole, AssignmentRequest request) {
        Assignment a = requireAssignment(assignmentId);
        requireCourseOwnership(a.getCourseId(), actorId, actorRole);
        validateSectionIfPresent(a.getCourseId(), request.sectionId());
        validateMarks(request.maxMarks(), request.passingMarks());

        boolean hasSubmissions = submissionRepository.existsByAssignmentId(a.getId());
        if (hasSubmissions && (a.getMaxMarks().compareTo(scale2(request.maxMarks())) != 0
                || a.getPassingMarks().compareTo(scale2(request.passingMarks())) != 0)) {
            throw new AssessmentException(HttpStatus.CONFLICT, "SUBMISSIONS_EXIST",
                    "Cannot change max marks or passing marks after students have submitted");
        }

        a.setSectionId(blankToNull(request.sectionId()));
        a.setTitle(TextSanitizer.sanitizePlainText(request.title()));
        a.setDescription(TextSanitizer.sanitizePlainText(request.description()));
        a.setInstructions(TextSanitizer.sanitizePlainText(request.instructions()));
        a.setMaxMarks(scale2(request.maxMarks()));
        a.setPassingMarks(scale2(request.passingMarks()));
        a.setDueAt(request.dueAt());
        a.setLateSubmissionAllowed(Boolean.TRUE.equals(request.lateSubmissionAllowed()));
        if (request.requiredForCompletion() != null) {
            a.setRequiredForCompletion(request.requiredForCompletion());
        }
        a.setAllowedFormats(normalizeAllowedFormats(request.allowedFormats()));
        if (request.maxAttempts() != null) {
            a.setMaxAttempts(request.maxAttempts());
        }
        if (a.getStatus() == AssessmentStatus.PUBLISHED) {
            a.setVersionNumber(a.getVersionNumber() + 1);
        }
        a.setUpdatedAt(Instant.now());
        a = assignmentRepository.saveAndFlush(a);
        if (a.getStatus() == AssessmentStatus.PUBLISHED) {
            syncCoordinator.syncCourseRequirements(a.getCourseId());
        }
        return toAssignmentResponse(a);
    }

    @Override
    @Transactional
    public AssignmentResponse publishAssignment(String assignmentId, String actorId, String actorRole) {
        Assignment a = requireAssignment(assignmentId);
        requireCourseOwnership(a.getCourseId(), actorId, actorRole);
        if (a.getStatus() == AssessmentStatus.ARCHIVED) {
            throw new AssessmentException(HttpStatus.CONFLICT, "INVALID_STATE", "Archived assignments cannot be re-published");
        }
        validateMarks(a.getMaxMarks(), a.getPassingMarks());
        Instant now = Instant.now();
        a.setStatus(AssessmentStatus.PUBLISHED);
        if (a.getPublishedAt() == null) {
            a.setPublishedAt(now);
        }
        a.setUpdatedAt(now);
        a = assignmentRepository.saveAndFlush(a);
        syncCoordinator.syncCourseRequirements(a.getCourseId());
        return toAssignmentResponse(a);
    }

    @Override
    @Transactional
    public AssignmentResponse archiveAssignment(String assignmentId, String actorId, String actorRole) {
        Assignment a = requireAssignment(assignmentId);
        requireCourseOwnership(a.getCourseId(), actorId, actorRole);
        a.setStatus(AssessmentStatus.ARCHIVED);
        a.setUpdatedAt(Instant.now());
        a = assignmentRepository.saveAndFlush(a);
        syncCoordinator.syncCourseRequirements(a.getCourseId());
        return toAssignmentResponse(a);
    }

    @Override
    @Transactional
    public void deleteDraftAssignment(String assignmentId, String actorId, String actorRole) {
        Assignment a = requireAssignment(assignmentId);
        requireCourseOwnership(a.getCourseId(), actorId, actorRole);
        if (a.getStatus() != AssessmentStatus.DRAFT || submissionRepository.existsByAssignmentId(a.getId())) {
            throw new AssessmentException(HttpStatus.CONFLICT, "CANNOT_DELETE_ASSIGNMENT",
                    "Only draft assignments without submissions can be deleted");
        }
        List<AssignmentAttachment> atts = assignmentAttachmentRepository.findByAssignmentIdOrderByCreatedAtAsc(a.getId());
        List<AssessmentFile> filesToDelete = atts.stream().map(AssignmentAttachment::getFile).toList();
        assignmentAttachmentRepository.deleteAll(atts);
        assignmentAttachmentRepository.flush();
        assignmentRepository.delete(a);
        assignmentRepository.flush();
        for (AssessmentFile f : filesToDelete) {
            storageService.deleteObjectQuietly(f.getObjectKey());
            fileRepository.delete(f);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AssignmentResponse getAssignment(String assignmentId, String actorId, String actorRole) {
        Assignment a = requireAssignment(assignmentId);
        if ("ADMIN".equals(actorRole) || ("INSTRUCTOR".equals(actorRole) && isCourseOwner(a.getCourseId(), actorId))) {
            return toAssignmentResponse(a);
        }
        if (a.getStatus() != AssessmentStatus.PUBLISHED) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Assignment is not published");
        }
        requireEnrolledStudent(actorId, a.getCourseId());
        return toAssignmentResponse(a);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssignmentResponse> listCourseAssignments(String courseId, String actorId, String actorRole) {
        boolean ownerOrAdmin = "ADMIN".equals(actorRole) || ("INSTRUCTOR".equals(actorRole) && isCourseOwner(courseId, actorId));
        List<Assignment> list;
        if (ownerOrAdmin) {
            list = assignmentRepository.findByCourseIdOrderByCreatedAtAsc(courseId);
        } else {
            requireEnrolledStudent(actorId, courseId);
            list = assignmentRepository.findByCourseIdAndStatusOrderByCreatedAtAsc(courseId, AssessmentStatus.PUBLISHED);
        }
        return list.stream().map(this::toAssignmentResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MyAssignmentSummaryResponse> listMyCourseAssignments(String studentId, String courseId) {
        requireEnrolledStudent(studentId, courseId);
        List<Assignment> published = assignmentRepository.findByCourseIdAndStatusOrderByCreatedAtAsc(
                courseId, AssessmentStatus.PUBLISHED);
        List<MyAssignmentSummaryResponse> out = new ArrayList<>();
        for (Assignment a : published) {
            List<AssignmentSubmission> mine = submissionRepository
                    .findByAssignmentIdAndStudentIdOrderByAttemptNumberDesc(a.getId(), studentId);
            int used = mine.size();
            boolean passed = mine.stream().anyMatch(s -> Boolean.TRUE.equals(s.getPassed()));
            AssignmentSubmission latest = mine.isEmpty() ? null : mine.get(0);
            boolean deadlineOpen = a.getDueAt() == null || !Instant.now().isAfter(a.getDueAt()) || a.isLateSubmissionAllowed();
            boolean canSubmit = deadlineOpen && !passed && (used < a.getMaxAttempts()
                    || (latest != null && latest.getStatus() == SubmissionStatus.RETURNED_FOR_REVISION));
            out.add(new MyAssignmentSummaryResponse(
                    a.getId(), a.getCourseId(), a.getTitle(), a.getMaxMarks(), a.getPassingMarks(),
                    a.getDueAt(), a.isRequiredForCompletion(), a.getMaxAttempts(), used, passed,
                    latest != null ? latest.getStatus() : null,
                    latest != null ? latest.getMarks() : null,
                    latest != null ? latest.getPercentage() : null,
                    latest != null ? latest.getId() : null,
                    canSubmit));
        }
        return out;
    }

    @Override
    @Transactional
    public FileAttachmentResponse uploadAssignmentAttachment(
            String assignmentId, String actorId, String actorRole, MultipartFile file, String title) {
        Assignment a = requireAssignment(assignmentId);
        requireCourseOwnership(a.getCourseId(), actorId, actorRole);
        AssessmentFile stored = storageService.storeFile(
                file, a.getCourseId(), actorId, FileScope.ASSIGNMENT_ATTACHMENT,
                "courses/" + a.getCourseId() + "/assignments/" + a.getId(), VALID_FORMATS);
        AssignmentAttachment att = new AssignmentAttachment();
        att.setId(UUID.randomUUID().toString());
        att.setAssignment(a);
        att.setFile(stored);
        att.setTitle(StringUtils.hasText(title) ? TextSanitizer.sanitizePlainText(title) : stored.getOriginalFilename());
        att.setCreatedAt(Instant.now());
        att = assignmentAttachmentRepository.saveAndFlush(att);
        return toFileAttachmentResponse(att.getId(), stored, att.getTitle(), att.getCreatedAt());
    }

    // ---------------- Student Submissions ----------------

    @Override
    @Transactional
    public SubmissionResponse submitAssignment(
            String assignmentId, String studentId, String textAnswer, List<MultipartFile> files) {
        Assignment a = requireAssignment(assignmentId);
        if (a.getStatus() != AssessmentStatus.PUBLISHED) {
            throw new AssessmentException(HttpStatus.CONFLICT, "ASSIGNMENT_NOT_PUBLISHED",
                    "Only published assignments accept submissions");
        }
        requireEnrolledStudent(studentId, a.getCourseId());

        String cleanedText = TextSanitizer.sanitizePlainText(textAnswer);
        boolean hasFiles = files != null && files.stream().anyMatch(f -> f != null && !f.isEmpty());
        if (!StringUtils.hasText(cleanedText) && !hasFiles) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "EMPTY_SUBMISSION",
                    "Provide a written answer or attach at least one valid file");
        }

        Instant now = Instant.now();
        boolean late = a.getDueAt() != null && now.isAfter(a.getDueAt());
        if (late && !a.isLateSubmissionAllowed()) {
            throw new AssessmentException(HttpStatus.CONFLICT, "DEADLINE_PASSED",
                    "The submission deadline has passed and late submissions are not allowed");
        }

        List<AssignmentSubmission> existing = submissionRepository
                .findByAssignmentIdAndStudentIdOrderByAttemptNumberDesc(a.getId(), studentId);
        boolean alreadyPassed = existing.stream().anyMatch(s -> Boolean.TRUE.equals(s.getPassed()));
        if (alreadyPassed) {
            throw new AssessmentException(HttpStatus.CONFLICT, "ALREADY_PASSED",
                    "You have already passed this assignment");
        }
        AssignmentSubmission latest = existing.isEmpty() ? null : existing.get(0);
        if (latest != null && (latest.getStatus() == SubmissionStatus.SUBMITTED || latest.getStatus() == SubmissionStatus.LATE_SUBMITTED)) {
            throw new AssessmentException(HttpStatus.CONFLICT, "SUBMISSION_PENDING_GRADING",
                    "Your latest submission is awaiting grading; wait for feedback or revision request");
        }
        if (existing.size() >= a.getMaxAttempts()) {
            throw new AssessmentException(HttpStatus.CONFLICT, "MAX_ATTEMPTS_REACHED",
                    "Maximum submission attempts (" + a.getMaxAttempts() + ") reached");
        }

        Set<String> allowedFormats = parseAllowedFormats(a.getAllowedFormats());
        List<AssessmentFile> storedFiles = new ArrayList<>();
        if (files != null) {
            for (MultipartFile mf : files) {
                if (mf == null || mf.isEmpty()) continue;
                storedFiles.add(storageService.storeFile(
                        mf, a.getCourseId(), studentId, FileScope.SUBMISSION_ATTACHMENT,
                        "courses/" + a.getCourseId() + "/submissions/" + a.getId() + "/" + studentId,
                        allowedFormats));
            }
        }

        try {
            AssignmentSubmission sub = new AssignmentSubmission();
            sub.setId(UUID.randomUUID().toString());
            sub.setAssignment(a);
            sub.setCourseId(a.getCourseId());
            sub.setStudentId(studentId);
            sub.setStudentName(resolveStudentName(studentId));
            sub.setAttemptNumber(existing.size() + 1);
            sub.setTextAnswer(cleanedText);
            sub.setStatus(late ? SubmissionStatus.LATE_SUBMITTED : SubmissionStatus.SUBMITTED);
            sub.setLate(late);
            sub.setSubmittedAt(now);
            sub.setUpdatedAt(now);
            sub = submissionRepository.saveAndFlush(sub);

            for (AssessmentFile sf : storedFiles) {
                SubmissionAttachment sa = new SubmissionAttachment();
                sa.setId(UUID.randomUUID().toString());
                sa.setSubmission(sub);
                sa.setFile(sf);
                sa.setCreatedAt(now);
                submissionAttachmentRepository.save(sa);
            }
            recordHistory(sub, null, sub.getStatus().name(), studentId, "STUDENT",
                    late ? "Submitted after deadline (late submission allowed)" : "Submitted assignment");
            submissionAttachmentRepository.flush();

            // Submission alone NEVER counts as passing. Sync status (passed=false unless already passed).
            syncCoordinator.syncStudentStatus(
                    a.getCourseId(), studentId, a.getId(), "ASSIGNMENT",
                    sub.getStatus().name(), false, null, sub.getAttemptNumber(), null);
            return toSubmissionResponse(sub, true);
        } catch (RuntimeException ex) {
            for (AssessmentFile sf : storedFiles) {
                storageService.deleteObjectQuietly(sf.getObjectKey());
            }
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubmissionResponse> getMySubmissions(String assignmentId, String studentId) {
        Assignment a = requireAssignment(assignmentId);
        requireEnrolledStudent(studentId, a.getCourseId());
        return submissionRepository.findByAssignmentIdAndStudentIdOrderByAttemptNumberDesc(a.getId(), studentId).stream()
                .map(s -> toSubmissionResponse(s, true))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SubmissionResponse> listSubmissions(
            String assignmentId, String actorId, String actorRole, SubmissionStatus status, String q, int page, int size) {
        Assignment a = requireAssignment(assignmentId);
        requireCourseOwnership(a.getCourseId(), actorId, actorRole);
        Sort sort = Sort.by(Sort.Direction.DESC, "submittedAt");
        Page<AssignmentSubmission> result = submissionRepository.searchByAssignment(
                a.getId(), status, blankToNull(q), PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), sort));
        return new PageResponse<>(
                result.getContent().stream().map(s -> toSubmissionResponse(s, true)).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(),
                result.isFirst(), result.isLast(), "submittedAt,desc");
    }

    @Override
    @Transactional(readOnly = true)
    public SubmissionResponse getSubmission(String submissionId, String actorId, String actorRole) {
        AssignmentSubmission sub = requireSubmission(submissionId);
        boolean allowed = "ADMIN".equals(actorRole)
                || sub.getStudentId().equals(actorId)
                || ("INSTRUCTOR".equals(actorRole) && isCourseOwner(sub.getCourseId(), actorId));
        if (!allowed) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot access this submission");
        }
        return toSubmissionResponse(sub, true);
    }

    // ---------------- Grading ----------------

    @Override
    @Transactional
    public SubmissionResponse gradeSubmission(
            String submissionId, String actorId, String actorRole, GradeSubmissionRequest request) {
        AssignmentSubmission sub = requireSubmission(submissionId);
        Assignment a = sub.getAssignment();
        requireCourseOwnership(a.getCourseId(), actorId, actorRole);

        BigDecimal marks = scale2(request.marks());
        if (marks.compareTo(BigDecimal.ZERO) < 0 || marks.compareTo(a.getMaxMarks()) > 0) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_MARKS",
                    "Marks must be between 0 and " + a.getMaxMarks());
        }

        BigDecimal pct = marks.multiply(new BigDecimal("100"))
                .divide(a.getMaxMarks(), 2, RoundingMode.HALF_UP);
        boolean passed = marks.compareTo(a.getPassingMarks()) >= 0;
        String feedback = TextSanitizer.sanitizePlainText(request.feedback());
        Instant now = Instant.now();
        String prevStatus = sub.getStatus().name();

        sub.setMarks(marks);
        sub.setPercentage(pct);
        sub.setPassed(passed);
        sub.setFeedback(feedback);
        sub.setStatus(SubmissionStatus.GRADED);
        sub.setGradedBy(actorId);
        sub.setGradedAt(now);
        sub.setUpdatedAt(now);
        sub = submissionRepository.saveAndFlush(sub);

        SubmissionGrade grade = new SubmissionGrade();
        grade.setId(UUID.randomUUID().toString());
        grade.setSubmission(sub);
        grade.setMarks(marks);
        grade.setMaxMarks(a.getMaxMarks());
        grade.setPercentage(pct);
        grade.setPassed(passed);
        grade.setFeedback(feedback);
        grade.setGradedBy(actorId);
        grade.setGradedByRole(actorRole);
        grade.setCreatedAt(now);
        gradeRepository.saveAndFlush(grade);

        recordHistory(sub, prevStatus, SubmissionStatus.GRADED.name(), actorId, actorRole,
                "Graded " + marks + "/" + a.getMaxMarks() + (passed ? " (PASS)" : " (FAIL)"));

        boolean everPassed = submissionRepository.existsByAssignmentIdAndStudentIdAndPassedTrue(a.getId(), sub.getStudentId());
        int totalAttempts = (int) submissionRepository.countByAssignmentIdAndStudentId(a.getId(), sub.getStudentId());
        syncCoordinator.syncStudentStatus(
                a.getCourseId(), sub.getStudentId(), a.getId(), "ASSIGNMENT",
                SubmissionStatus.GRADED.name(), everPassed, pct, totalAttempts, everPassed ? now : null);

        return toSubmissionResponse(sub, true);
    }

    @Override
    @Transactional
    public SubmissionResponse requestRevision(
            String submissionId, String actorId, String actorRole, RequestRevisionRequest request) {
        AssignmentSubmission sub = requireSubmission(submissionId);
        requireCourseOwnership(sub.getCourseId(), actorId, actorRole);
        String prev = sub.getStatus().name();
        String feedback = TextSanitizer.sanitizePlainText(request.feedback());
        Instant now = Instant.now();
        sub.setStatus(SubmissionStatus.RETURNED_FOR_REVISION);
        sub.setFeedback(feedback);
        sub.setUpdatedAt(now);
        sub = submissionRepository.saveAndFlush(sub);
        recordHistory(sub, prev, SubmissionStatus.RETURNED_FOR_REVISION.name(), actorId, actorRole,
                "Returned for revision");
        return toSubmissionResponse(sub, true);
    }

    @Override
    @Transactional(readOnly = true)
    public AssignmentStatisticsResponse getAssignmentStatistics(String assignmentId, String actorId, String actorRole) {
        Assignment a = requireAssignment(assignmentId);
        requireCourseOwnership(a.getCourseId(), actorId, actorRole);
        long total = submissionRepository.countByAssignmentId(a.getId());
        long pending = submissionRepository.countByAssignmentIdAndStatus(a.getId(), SubmissionStatus.SUBMITTED)
                + submissionRepository.countByAssignmentIdAndStatus(a.getId(), SubmissionStatus.LATE_SUBMITTED);
        long graded = submissionRepository.countByAssignmentIdAndStatus(a.getId(), SubmissionStatus.GRADED);
        long returned = submissionRepository.countByAssignmentIdAndStatus(a.getId(), SubmissionStatus.RETURNED_FOR_REVISION);
        List<AssignmentSubmission> all = submissionRepository.searchByAssignment(
                a.getId(), null, null, PageRequest.of(0, 500)).getContent();
        long uniqueStudents = all.stream().map(AssignmentSubmission::getStudentId).distinct().count();
        long passedStudents = all.stream().filter(s -> Boolean.TRUE.equals(s.getPassed()))
                .map(AssignmentSubmission::getStudentId).distinct().count();
        long failedGraded = all.stream().filter(s -> s.getStatus() == SubmissionStatus.GRADED && Boolean.FALSE.equals(s.getPassed())).count();
        List<BigDecimal> pcts = all.stream().map(AssignmentSubmission::getPercentage).filter(p -> p != null).toList();
        BigDecimal avg = pcts.isEmpty() ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : pcts.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(pcts.size()), 2, RoundingMode.HALF_UP);
        return new AssignmentStatisticsResponse(a.getId(), total, uniqueStudents, pending, graded, returned,
                passedStudents, failedGraded, avg);
    }

    // ---------------- Secure File Download ----------------

    @Override
    @Transactional(readOnly = true)
    public AssessmentFile authorizeFileDownload(String fileId, String actorId, String actorRole) {
        AssessmentFile file = fileRepository.findById(fileId)
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "FILE_NOT_FOUND", "File not found"));
        boolean ownerOrAdmin = "ADMIN".equals(actorRole)
                || ("INSTRUCTOR".equals(actorRole) && isCourseOwner(file.getCourseId(), actorId));
        if (ownerOrAdmin) {
            return file;
        }
        if (file.getFileScope() == FileScope.ASSIGNMENT_ATTACHMENT) {
            Optional<AssignmentAttachment> att = assignmentAttachmentRepository.findByFileId(file.getId());
            if (att.isPresent() && att.get().getAssignment().getStatus() == AssessmentStatus.PUBLISHED) {
                requireEnrolledStudent(actorId, file.getCourseId());
                return file;
            }
            throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not authorized to download this file");
        }
        // Private submission attachment: strictly owner student, course instructor, or admin
        if (file.getOwnerId().equals(actorId)) {
            return file;
        }
        throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                "You cannot download another student's submission file");
    }

    @Override
    @Transactional(readOnly = true)
    public CourseAssessmentAnalyticsResponse getCourseAnalytics(String courseId, String actorId, String actorRole) {
        requireCourseOwnership(courseId, actorId, actorRole);
        long pubA = assignmentRepository.findByCourseIdAndStatusOrderByCreatedAtAsc(courseId, AssessmentStatus.PUBLISHED).size();
        long reqA = assignmentRepository.countByCourseIdAndStatusAndRequiredForCompletionTrue(courseId, AssessmentStatus.PUBLISHED);
        long pubQ = quizRepository.findByCourseIdAndStatusOrderByCreatedAtAsc(courseId, AssessmentStatus.PUBLISHED).size();
        long reqQ = quizRepository.countByCourseIdAndStatusAndRequiredForCompletionTrue(courseId, AssessmentStatus.PUBLISHED);
        long pending = submissionRepository.countPendingGradingByCourse(courseId);
        return new CourseAssessmentAnalyticsResponse(courseId, pubA, reqA, pubQ, reqQ, pending, syncQueueRepository.count());
    }

    @Override
    @Transactional(readOnly = true)
    public InstructorAssessmentStatsResponse getInstructorStats(String instructorId) {
        long pending = submissionRepository.countPendingGradingByInstructor(instructorId);
        long pubA = assignmentRepository.findByInstructorIdOrderByUpdatedAtDesc(instructorId).stream()
                .filter(a -> a.getStatus() == AssessmentStatus.PUBLISHED).count();
        long pubQ = quizRepository.findByInstructorIdOrderByUpdatedAtDesc(instructorId).stream()
                .filter(q -> q.getStatus() == AssessmentStatus.PUBLISHED).count();
        return new InstructorAssessmentStatsResponse(pending, pubA, pubQ);
    }

    // ---------------- Helpers ----------------

    private Assignment requireAssignment(String id) {
        return assignmentRepository.findById(id)
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "ASSIGNMENT_NOT_FOUND", "Assignment not found"));
    }

    private AssignmentSubmission requireSubmission(String id) {
        return submissionRepository.findById(id)
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "SUBMISSION_NOT_FOUND", "Submission not found"));
    }

    private CourseServiceClient.CourseSummaryDto requireCourseExists(String courseId) {
        try {
            CourseServiceClient.CourseSummaryDto c = courseClient.getCourseSummary(courseId);
            if (c == null || !c.exists()) {
                throw new AssessmentException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found");
            }
            return c;
        } catch (AssessmentException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new AssessmentException(HttpStatus.SERVICE_UNAVAILABLE, "COURSE_SERVICE_UNAVAILABLE",
                    "Unable to verify course details right now");
        }
    }

    private void requireCourseOwnership(String courseId, String actorId, String actorRole) {
        if ("ADMIN".equals(actorRole)) return;
        if (!"INSTRUCTOR".equals(actorRole) || !isCourseOwner(courseId, actorId)) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Only the owning instructor or administrator can manage this resource");
        }
    }

    private boolean isCourseOwner(String courseId, String instructorId) {
        try {
            CourseServiceClient.CourseOwnershipDto dto = courseClient.checkOwnership(courseId, instructorId);
            return dto != null && dto.owner();
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private void validateSectionIfPresent(String courseId, String sectionId) {
        if (!StringUtils.hasText(sectionId)) return;
        try {
            CourseServiceClient.SectionValidationDto dto = courseClient.validateSection(courseId, sectionId.trim());
            if (dto == null || !dto.valid()) {
                throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_SECTION",
                        "Section does not belong to this course");
            }
        } catch (AssessmentException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new AssessmentException(HttpStatus.SERVICE_UNAVAILABLE, "COURSE_SERVICE_UNAVAILABLE",
                    "Unable to validate course section");
        }
    }

    private void requireEnrolledStudent(String studentId, String courseId) {
        try {
            EnrollmentServiceClient.EnrollmentCheckDto check = enrollmentClient.checkEnrollment(studentId, courseId);
            if (check == null || !check.enrolled()) {
                throw new AssessmentException(HttpStatus.FORBIDDEN, "NOT_ENROLLED",
                        "Active enrollment is required to access this assessment");
            }
        } catch (AssessmentException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new AssessmentException(HttpStatus.SERVICE_UNAVAILABLE, "ENROLLMENT_SERVICE_UNAVAILABLE",
                    "Unable to verify enrollment status right now");
        }
    }

    private String resolveStudentName(String studentId) {
        try {
            UserServiceClient.InternalUserDto u = userClient.getUser(studentId);
            if (u != null && StringUtils.hasText(u.fullName())) {
                return u.fullName();
            }
        } catch (RuntimeException ignored) {
        }
        return "LearnSphere Student";
    }

    private void validateMarks(BigDecimal max, BigDecimal passing) {
        if (max == null || max.compareTo(BigDecimal.ZERO) <= 0) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_MARKS", "Maximum marks must be positive");
        }
        if (passing == null || passing.compareTo(BigDecimal.ZERO) < 0 || passing.compareTo(max) > 0) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_MARKS",
                    "Passing marks must be between 0 and maximum marks");
        }
    }

    private String normalizeAllowedFormats(String raw) {
        if (!StringUtils.hasText(raw)) return "PDF,DOCX,TXT,JAVA,ZIP,PNG,JPEG";
        Set<String> cleaned = Arrays.stream(raw.split(","))
                .map(s -> s.trim().toUpperCase(Locale.ROOT))
                .map(s -> s.equals("JPG") ? "JPEG" : s)
                .filter(VALID_FORMATS::contains)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (cleaned.isEmpty()) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_FORMATS",
                    "Specify at least one valid format: PDF, DOCX, TXT, JAVA, ZIP, PNG, JPEG");
        }
        return String.join(",", cleaned);
    }

    private Set<String> parseAllowedFormats(String raw) {
        return Arrays.stream(raw.split(",")).map(String::trim).filter(StringUtils::hasText).collect(Collectors.toSet());
    }

    private void recordHistory(AssignmentSubmission sub, String from, String to, String actorId, String actorRole, String note) {
        SubmissionHistory h = new SubmissionHistory();
        h.setId(UUID.randomUUID().toString());
        h.setSubmission(sub);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setActorId(actorId);
        h.setActorRole(actorRole);
        h.setNote(note);
        h.setCreatedAt(Instant.now());
        historyRepository.save(h);
    }

    private AssignmentResponse toAssignmentResponse(Assignment a) {
        List<FileAttachmentResponse> atts = assignmentAttachmentRepository
                .findByAssignmentIdOrderByCreatedAtAsc(a.getId()).stream()
                .map(att -> toFileAttachmentResponse(att.getId(), att.getFile(), att.getTitle(), att.getCreatedAt()))
                .toList();
        long total = submissionRepository.countByAssignmentId(a.getId());
        long pending = submissionRepository.countByAssignmentIdAndStatus(a.getId(), SubmissionStatus.SUBMITTED)
                + submissionRepository.countByAssignmentIdAndStatus(a.getId(), SubmissionStatus.LATE_SUBMITTED);
        long passed = submissionRepository.countByAssignmentIdAndPassedTrue(a.getId());
        return new AssignmentResponse(
                a.getId(), a.getCourseId(), a.getSectionId(), a.getInstructorId(),
                a.getTitle(), a.getDescription(), a.getInstructions(),
                a.getMaxMarks(), a.getPassingMarks(), a.getDueAt(),
                a.isLateSubmissionAllowed(), a.isRequiredForCompletion(), a.getAllowedFormats(),
                a.getMaxAttempts(), a.getStatus(), a.getVersionNumber(), a.getPublishedAt(),
                a.getCreatedAt(), a.getUpdatedAt(), atts, total, pending, passed);
    }

    private SubmissionResponse toSubmissionResponse(AssignmentSubmission s, boolean includeDetails) {
        Assignment a = s.getAssignment();
        List<FileAttachmentResponse> atts = submissionAttachmentRepository
                .findBySubmissionIdOrderByCreatedAtAsc(s.getId()).stream()
                .map(sa -> toFileAttachmentResponse(sa.getId(), sa.getFile(), sa.getFile().getOriginalFilename(), sa.getCreatedAt()))
                .toList();
        List<GradeRecordResponse> grades = includeDetails
                ? gradeRepository.findBySubmissionIdOrderByCreatedAtDesc(s.getId()).stream()
                        .map(g -> new GradeRecordResponse(g.getId(), g.getMarks(), g.getMaxMarks(),
                                g.getPercentage(), g.isPassed(), g.getFeedback(), g.getGradedBy(), g.getGradedByRole(), g.getCreatedAt()))
                        .toList()
                : List.of();
        List<SubmissionHistoryResponse> hist = includeDetails
                ? historyRepository.findBySubmissionIdOrderByCreatedAtDesc(s.getId()).stream()
                        .map(h -> new SubmissionHistoryResponse(h.getId(), h.getFromStatus(), h.getToStatus(),
                                h.getActorId(), h.getActorRole(), h.getNote(), h.getCreatedAt()))
                        .toList()
                : List.of();
        return new SubmissionResponse(
                s.getId(), a.getId(), a.getTitle(), s.getCourseId(), s.getStudentId(), s.getStudentName(),
                s.getAttemptNumber(), s.getTextAnswer(), s.getStatus(), s.isLate(),
                s.getMarks(), a.getMaxMarks(), a.getPassingMarks(), s.getPercentage(), s.getPassed(),
                s.getFeedback(), s.getGradedBy(), s.getGradedAt(), s.getSubmittedAt(), s.getUpdatedAt(),
                atts, grades, hist);
    }

    private FileAttachmentResponse toFileAttachmentResponse(String id, AssessmentFile f, String title, Instant createdAt) {
        return new FileAttachmentResponse(id, f.getId(), title, f.getOriginalFilename(),
                f.getContentType(), f.getFileSizeBytes(), createdAt);
    }

    private BigDecimal scale2(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    private String blankToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
