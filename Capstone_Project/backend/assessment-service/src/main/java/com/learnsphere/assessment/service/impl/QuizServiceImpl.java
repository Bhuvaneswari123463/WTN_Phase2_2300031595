package com.learnsphere.assessment.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnsphere.assessment.client.CourseServiceClient;
import com.learnsphere.assessment.client.EnrollmentServiceClient;
import com.learnsphere.assessment.client.UserServiceClient;
import com.learnsphere.assessment.dto.request.AssessmentRequests.OptionInput;
import com.learnsphere.assessment.dto.request.AssessmentRequests.QuestionRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.QuizRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.ReorderQuestionsRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.SaveAnswerItem;
import com.learnsphere.assessment.dto.request.AssessmentRequests.SaveAnswersRequest;
import com.learnsphere.assessment.dto.response.AssessmentResponses.AttemptOptionResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.AttemptQuestionResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuestionOptionResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuestionResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuizAnalyticsResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuizAttemptResultResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuizAttemptSummaryResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuizAttemptViewResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuizResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.QuizResultQuestionReview;
import com.learnsphere.assessment.entity.AssessmentEnums.AssessmentStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.AttemptStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.QuestionType;
import com.learnsphere.assessment.entity.AssessmentEnums.ReviewPolicy;
import com.learnsphere.assessment.entity.QuestionOption;
import com.learnsphere.assessment.entity.Quiz;
import com.learnsphere.assessment.entity.QuizAttempt;
import com.learnsphere.assessment.entity.QuizAttemptAnswer;
import com.learnsphere.assessment.entity.QuizQuestion;
import com.learnsphere.assessment.entity.QuizVersion;
import com.learnsphere.assessment.exception.AssessmentException;
import com.learnsphere.assessment.repository.QuestionOptionRepository;
import com.learnsphere.assessment.repository.QuizAttemptAnswerRepository;
import com.learnsphere.assessment.repository.QuizAttemptRepository;
import com.learnsphere.assessment.repository.QuizQuestionRepository;
import com.learnsphere.assessment.repository.QuizRepository;
import com.learnsphere.assessment.repository.QuizVersionRepository;
import com.learnsphere.assessment.service.AssessmentSyncCoordinator;
import com.learnsphere.assessment.service.QuizService;
import com.learnsphere.assessment.util.TextSanitizer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class QuizServiceImpl implements QuizService {

    // Immutable snapshot stored per published quiz version so edits never alter historical results.
    public record SnapshotOption(String id, String optionText, boolean correct) {}
    public record SnapshotQuestion(
            String id, String questionText, QuestionType questionType,
            BigDecimal marks, String explanation, List<SnapshotOption> options) {}

    private final QuizRepository quizRepository;
    private final QuizVersionRepository versionRepository;
    private final QuizQuestionRepository questionRepository;
    private final QuestionOptionRepository optionRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizAttemptAnswerRepository answerRepository;
    private final AssessmentSyncCoordinator syncCoordinator;
    private final CourseServiceClient courseClient;
    private final EnrollmentServiceClient enrollmentClient;
    private final UserServiceClient userClient;
    private final ObjectMapper objectMapper;

    public QuizServiceImpl(
            QuizRepository quizRepository,
            QuizVersionRepository versionRepository,
            QuizQuestionRepository questionRepository,
            QuestionOptionRepository optionRepository,
            QuizAttemptRepository attemptRepository,
            QuizAttemptAnswerRepository answerRepository,
            AssessmentSyncCoordinator syncCoordinator,
            CourseServiceClient courseClient,
            EnrollmentServiceClient enrollmentClient,
            UserServiceClient userClient,
            ObjectMapper objectMapper) {
        this.quizRepository = quizRepository;
        this.versionRepository = versionRepository;
        this.questionRepository = questionRepository;
        this.optionRepository = optionRepository;
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.syncCoordinator = syncCoordinator;
        this.courseClient = courseClient;
        this.enrollmentClient = enrollmentClient;
        this.userClient = userClient;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public QuizResponse createQuiz(String actorId, String actorRole, QuizRequest request) {
        String courseId = request.courseId().trim();
        CourseServiceClient.CourseSummaryDto course = requireCourseExists(courseId);
        requireCourseOwnership(courseId, actorId, actorRole);
        validateSectionIfPresent(courseId, request.sectionId());
        BigDecimal passingPct = request.passingPercentage() == null
                ? new BigDecimal("70.00")
                : request.passingPercentage().setScale(2, RoundingMode.HALF_UP);
        validatePassingPct(passingPct);

        Instant now = Instant.now();
        Quiz q = new Quiz();
        q.setId(UUID.randomUUID().toString());
        q.setCourseId(courseId);
        q.setSectionId(blankToNull(request.sectionId()));
        q.setInstructorId("ADMIN".equals(actorRole) ? course.instructorId() : actorId);
        q.setTitle(TextSanitizer.sanitizePlainText(request.title()));
        q.setDescription(TextSanitizer.sanitizePlainText(request.description()));
        q.setInstructions(TextSanitizer.sanitizePlainText(request.instructions()));
        q.setDurationMinutes(request.durationMinutes() == null ? 20 : request.durationMinutes());
        q.setPassingPercentage(passingPct);
        q.setMaxAttempts(request.maxAttempts() == null ? 3 : request.maxAttempts());
        q.setRequiredForCompletion(request.requiredForCompletion() == null || request.requiredForCompletion());
        q.setRandomizeQuestions(Boolean.TRUE.equals(request.randomizeQuestions()));
        q.setRandomizeOptions(Boolean.TRUE.equals(request.randomizeOptions()));
        q.setReviewPolicy(request.reviewPolicy() == null ? ReviewPolicy.AFTER_SUBMISSION : request.reviewPolicy());
        q.setStatus(AssessmentStatus.DRAFT);
        q.setCurrentVersionNumber(0);
        q.setCreatedAt(now);
        q.setUpdatedAt(now);
        return toQuizResponse(quizRepository.saveAndFlush(q), true);
    }

    @Override
    @Transactional
    public QuizResponse updateQuiz(String quizId, String actorId, String actorRole, QuizRequest request) {
        Quiz q = requireQuiz(quizId);
        requireCourseOwnership(q.getCourseId(), actorId, actorRole);
        validateSectionIfPresent(q.getCourseId(), request.sectionId());
        BigDecimal passingPct = request.passingPercentage() == null
                ? q.getPassingPercentage()
                : request.passingPercentage().setScale(2, RoundingMode.HALF_UP);
        validatePassingPct(passingPct);

        q.setSectionId(blankToNull(request.sectionId()));
        q.setTitle(TextSanitizer.sanitizePlainText(request.title()));
        q.setDescription(TextSanitizer.sanitizePlainText(request.description()));
        q.setInstructions(TextSanitizer.sanitizePlainText(request.instructions()));
        if (request.durationMinutes() != null) q.setDurationMinutes(request.durationMinutes());
        q.setPassingPercentage(passingPct);
        if (request.maxAttempts() != null) q.setMaxAttempts(request.maxAttempts());
        if (request.requiredForCompletion() != null) q.setRequiredForCompletion(request.requiredForCompletion());
        if (request.randomizeQuestions() != null) q.setRandomizeQuestions(request.randomizeQuestions());
        if (request.randomizeOptions() != null) q.setRandomizeOptions(request.randomizeOptions());
        if (request.reviewPolicy() != null) q.setReviewPolicy(request.reviewPolicy());
        q.setUpdatedAt(Instant.now());
        q = quizRepository.saveAndFlush(q);
        if (q.getStatus() == AssessmentStatus.PUBLISHED) {
            syncCoordinator.syncCourseRequirements(q.getCourseId());
        }
        return toQuizResponse(q, true);
    }

    @Override
    @Transactional(readOnly = true)
    public QuizResponse getQuiz(String quizId, String actorId, String actorRole) {
        Quiz q = requireQuiz(quizId);
        boolean ownerOrAdmin = "ADMIN".equals(actorRole) || ("INSTRUCTOR".equals(actorRole) && isCourseOwner(q.getCourseId(), actorId));
        if (ownerOrAdmin) {
            return toQuizResponse(q, true);
        }
        if (q.getStatus() != AssessmentStatus.PUBLISHED) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Quiz is not published");
        }
        requireEnrolledStudent(actorId, q.getCourseId());
        // NEVER expose questions or answer keys to students outside an active attempt.
        return toQuizResponse(q, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuizResponse> listCourseQuizzes(String courseId, String actorId, String actorRole) {
        boolean ownerOrAdmin = "ADMIN".equals(actorRole) || ("INSTRUCTOR".equals(actorRole) && isCourseOwner(courseId, actorId));
        if (ownerOrAdmin) {
            return quizRepository.findByCourseIdOrderByCreatedAtAsc(courseId).stream()
                    .map(q -> toQuizResponse(q, true))
                    .toList();
        }
        requireEnrolledStudent(actorId, courseId);
        return quizRepository.findByCourseIdAndStatusOrderByCreatedAtAsc(courseId, AssessmentStatus.PUBLISHED).stream()
                .map(q -> toQuizResponse(q, false))
                .toList();
    }

    @Override
    @Transactional
    public QuestionResponse addQuestion(String quizId, String actorId, String actorRole, QuestionRequest request) {
        Quiz q = requireQuiz(quizId);
        requireCourseOwnership(q.getCourseId(), actorId, actorRole);
        validateQuestion(request);

        int nextPos = (int) questionRepository.countByQuizId(quizId) + 1;
        Instant now = Instant.now();
        QuizQuestion qq = new QuizQuestion();
        qq.setId(UUID.randomUUID().toString());
        qq.setQuiz(q);
        qq.setQuestionText(TextSanitizer.sanitizePlainText(request.questionText()));
        qq.setQuestionType(request.questionType());
        qq.setMarks(request.marks().setScale(2, RoundingMode.HALF_UP));
        qq.setExplanation(TextSanitizer.sanitizePlainText(request.explanation()));
        qq.setPosition(nextPos);
        qq.setCreatedAt(now);
        qq.setUpdatedAt(now);
        qq = questionRepository.saveAndFlush(qq);

        List<QuestionOption> savedOpts = saveOptions(qq, request.options());
        return toQuestionResponse(qq, savedOpts);
    }

    @Override
    @Transactional
    public QuestionResponse updateQuestion(String questionId, String actorId, String actorRole, QuestionRequest request) {
        QuizQuestion qq = questionRepository.findById(questionId)
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "QUESTION_NOT_FOUND", "Question not found"));
        requireCourseOwnership(qq.getQuiz().getCourseId(), actorId, actorRole);
        validateQuestion(request);

        qq.setQuestionText(TextSanitizer.sanitizePlainText(request.questionText()));
        qq.setQuestionType(request.questionType());
        qq.setMarks(request.marks().setScale(2, RoundingMode.HALF_UP));
        qq.setExplanation(TextSanitizer.sanitizePlainText(request.explanation()));
        qq.setUpdatedAt(Instant.now());
        qq = questionRepository.saveAndFlush(qq);

        optionRepository.deleteByQuestionId(qq.getId());
        optionRepository.flush();
        List<QuestionOption> savedOpts = saveOptions(qq, request.options());
        return toQuestionResponse(qq, savedOpts);
    }

    @Override
    @Transactional
    public void deleteQuestion(String questionId, String actorId, String actorRole) {
        QuizQuestion qq = questionRepository.findById(questionId)
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "QUESTION_NOT_FOUND", "Question not found"));
        Quiz quiz = qq.getQuiz();
        requireCourseOwnership(quiz.getCourseId(), actorId, actorRole);
        questionRepository.delete(qq);
        questionRepository.flush();
        // Compact positions
        List<QuizQuestion> remaining = questionRepository.findByQuizIdOrderByPositionAsc(quiz.getId());
        for (int i = 0; i < remaining.size(); i++) {
            remaining.get(i).setPosition(i + 1);
        }
        questionRepository.saveAll(remaining);
    }

    @Override
    @Transactional
    public List<QuestionResponse> reorderQuestions(
            String quizId, String actorId, String actorRole, ReorderQuestionsRequest request) {
        Quiz q = requireQuiz(quizId);
        requireCourseOwnership(q.getCourseId(), actorId, actorRole);
        List<QuizQuestion> current = questionRepository.findByQuizIdOrderByPositionAsc(quizId);
        if (current.size() != request.questionIds().size()) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_REORDER",
                    "Reorder list must include every question in this quiz");
        }
        Map<String, QuizQuestion> byId = current.stream().collect(Collectors.toMap(QuizQuestion::getId, x -> x));
        List<QuizQuestion> out = new ArrayList<>();
        for (int i = 0; i < request.questionIds().size(); i++) {
            QuizQuestion qq = byId.get(request.questionIds().get(i));
            if (qq == null) {
                throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_REORDER", "Unknown question ID in reorder list");
            }
            qq.setPosition(i + 1);
            out.add(qq);
        }
        questionRepository.saveAllAndFlush(out);
        return out.stream().map(qq -> toQuestionResponse(qq, optionRepository.findByQuestionIdOrderByPositionAsc(qq.getId()))).toList();
    }

    @Override
    @Transactional
    public QuizResponse publishQuiz(String quizId, String actorId, String actorRole) {
        Quiz q = requireQuiz(quizId);
        requireCourseOwnership(q.getCourseId(), actorId, actorRole);
        if (q.getStatus() == AssessmentStatus.ARCHIVED) {
            throw new AssessmentException(HttpStatus.CONFLICT, "INVALID_STATE", "Archived quizzes cannot be re-published");
        }
        List<QuizQuestion> questions = questionRepository.findByQuizIdOrderByPositionAsc(quizId);
        if (questions.isEmpty()) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "EMPTY_QUIZ",
                    "Add at least one valid question before publishing the quiz");
        }

        List<SnapshotQuestion> snapshot = new ArrayList<>();
        BigDecimal totalMarks = BigDecimal.ZERO;
        for (QuizQuestion qq : questions) {
            List<QuestionOption> opts = optionRepository.findByQuestionIdOrderByPositionAsc(qq.getId());
            long correctCount = opts.stream().filter(QuestionOption::isCorrect).count();
            if (opts.size() < 2 || correctCount == 0) {
                throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_QUESTION",
                        "Every question must have at least 2 options and a valid correct answer");
            }
            totalMarks = totalMarks.add(qq.getMarks());
            snapshot.add(new SnapshotQuestion(
                    qq.getId(), qq.getQuestionText(), qq.getQuestionType(), qq.getMarks(), qq.getExplanation(),
                    opts.stream().map(o -> new SnapshotOption(o.getId(), o.getOptionText(), o.isCorrect())).toList()));
        }
        if (totalMarks.compareTo(BigDecimal.ZERO) <= 0) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_MARKS", "Quiz total marks must be positive");
        }

        int nextVer = q.getCurrentVersionNumber() + 1;
        Instant now = Instant.now();
        QuizVersion ver = new QuizVersion();
        ver.setId(UUID.randomUUID().toString());
        ver.setQuiz(q);
        ver.setVersionNumber(nextVer);
        ver.setDurationMinutes(q.getDurationMinutes());
        ver.setPassingPercentage(q.getPassingPercentage());
        ver.setTotalMarks(totalMarks.setScale(2, RoundingMode.HALF_UP));
        ver.setQuestionCount(questions.size());
        ver.setSnapshotJson(writeJson(snapshot));
        ver.setPublishedBy(actorId);
        ver.setPublishedAt(now);
        versionRepository.saveAndFlush(ver);

        q.setCurrentVersionNumber(nextVer);
        q.setStatus(AssessmentStatus.PUBLISHED);
        if (q.getPublishedAt() == null) q.setPublishedAt(now);
        q.setUpdatedAt(now);
        q = quizRepository.saveAndFlush(q);

        syncCoordinator.syncCourseRequirements(q.getCourseId());
        return toQuizResponse(q, true);
    }

    @Override
    @Transactional
    public QuizResponse archiveQuiz(String quizId, String actorId, String actorRole) {
        Quiz q = requireQuiz(quizId);
        requireCourseOwnership(q.getCourseId(), actorId, actorRole);
        q.setStatus(AssessmentStatus.ARCHIVED);
        q.setUpdatedAt(Instant.now());
        q = quizRepository.saveAndFlush(q);
        syncCoordinator.syncCourseRequirements(q.getCourseId());
        return toQuizResponse(q, true);
    }

    // ---------------- Student Quiz Attempts ----------------

    @Override
    @Transactional
    public QuizAttemptViewResponse startAttempt(String quizId, String studentId) {
        Quiz q = requireQuiz(quizId);
        if (q.getStatus() != AssessmentStatus.PUBLISHED || q.getCurrentVersionNumber() < 1) {
            throw new AssessmentException(HttpStatus.CONFLICT, "QUIZ_NOT_PUBLISHED", "Quiz is not available for attempts");
        }
        requireEnrolledStudent(studentId, q.getCourseId());

        // Resume existing active attempt if not expired; otherwise auto-submit expired attempt first.
        Optional<QuizAttempt> activeOpt = attemptRepository
                .findFirstByQuizIdAndStudentIdAndStatusOrderByAttemptNumberDesc(quizId, studentId, AttemptStatus.IN_PROGRESS);
        if (activeOpt.isPresent()) {
            QuizAttempt active = activeOpt.get();
            if (!Instant.now().isAfter(active.getExpiresAt())) {
                return buildAttemptView(active);
            }
            finalizeAttempt(active, true);
        }

        long used = attemptRepository.countByQuizIdAndStudentId(quizId, studentId);
        if (used >= q.getMaxAttempts()) {
            throw new AssessmentException(HttpStatus.CONFLICT, "MAX_ATTEMPTS_REACHED",
                    "Maximum quiz attempts (" + q.getMaxAttempts() + ") reached");
        }

        QuizVersion ver = versionRepository.findByQuizIdAndVersionNumber(quizId, q.getCurrentVersionNumber())
                .orElseThrow(() -> new AssessmentException(HttpStatus.CONFLICT, "QUIZ_VERSION_MISSING", "Published quiz snapshot missing"));
        List<SnapshotQuestion> snapshot = readSnapshot(ver.getSnapshotJson());

        List<String> qOrder = new ArrayList<>(snapshot.stream().map(SnapshotQuestion::id).toList());
        if (q.isRandomizeQuestions()) Collections.shuffle(qOrder);
        Map<String, List<String>> optOrders = new LinkedHashMap<>();
        for (SnapshotQuestion sq : snapshot) {
            List<String> oIds = new ArrayList<>(sq.options().stream().map(SnapshotOption::id).toList());
            if (q.isRandomizeOptions()) Collections.shuffle(oIds);
            optOrders.put(sq.id(), oIds);
        }

        Instant now = Instant.now();
        QuizAttempt attempt = new QuizAttempt();
        attempt.setId(UUID.randomUUID().toString());
        attempt.setQuiz(q);
        attempt.setQuizVersion(ver);
        attempt.setCourseId(q.getCourseId());
        attempt.setStudentId(studentId);
        attempt.setStudentName(resolveStudentName(studentId));
        attempt.setAttemptNumber((int) used + 1);
        attempt.setStatus(AttemptStatus.IN_PROGRESS);
        attempt.setQuestionOrderJson(writeJson(qOrder));
        attempt.setOptionOrdersJson(writeJson(optOrders));
        attempt.setTotalMarks(ver.getTotalMarks());
        attempt.setStartedAt(now);
        attempt.setExpiresAt(now.plus(Duration.ofMinutes(ver.getDurationMinutes())));
        attempt.setUpdatedAt(now);
        attempt = attemptRepository.saveAndFlush(attempt);
        return buildAttemptView(attempt);
    }

    @Override
    @Transactional
    public QuizAttemptViewResponse getAttempt(String attemptId, String actorId, String actorRole) {
        QuizAttempt attempt = requireAttempt(attemptId);
        boolean owner = attempt.getStudentId().equals(actorId);
        boolean staff = "ADMIN".equals(actorRole) || ("INSTRUCTOR".equals(actorRole) && isCourseOwner(attempt.getCourseId(), actorId));
        if (!owner && !staff) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot access this quiz attempt");
        }
        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS && Instant.now().isAfter(attempt.getExpiresAt())) {
            finalizeAttempt(attempt, true);
        }
        return buildAttemptView(attempt);
    }

    @Override
    @Transactional
    public QuizAttemptViewResponse saveAnswers(String attemptId, String studentId, SaveAnswersRequest request) {
        QuizAttempt attempt = requireAttempt(attemptId);
        if (!attempt.getStudentId().equals(studentId)) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can only save answers for your own attempt");
        }
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new AssessmentException(HttpStatus.CONFLICT, "ATTEMPT_CLOSED", "This quiz attempt is already submitted");
        }
        if (Instant.now().isAfter(attempt.getExpiresAt())) {
            finalizeAttempt(attempt, true);
            throw new AssessmentException(HttpStatus.CONFLICT, "ATTEMPT_EXPIRED",
                    "Quiz time expired; your saved answers were automatically submitted");
        }

        List<SnapshotQuestion> snapshot = readSnapshot(attempt.getQuizVersion().getSnapshotJson());
        Map<String, SnapshotQuestion> qMap = snapshot.stream().collect(Collectors.toMap(SnapshotQuestion::id, x -> x));
        Instant now = Instant.now();

        for (SaveAnswerItem item : request.answers()) {
            SnapshotQuestion sq = qMap.get(item.questionId());
            if (sq == null) {
                throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_QUESTION", "Question does not belong to this attempt");
            }
            Set<String> validOptIds = sq.options().stream().map(SnapshotOption::id).collect(Collectors.toSet());
            List<String> selected = item.selectedOptionIds() == null ? List.of()
                    : item.selectedOptionIds().stream().filter(validOptIds::contains).distinct().toList();
            if ((sq.questionType() == QuestionType.SINGLE_CHOICE || sq.questionType() == QuestionType.TRUE_FALSE) && selected.size() > 1) {
                throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_ANSWER",
                        "Only one option may be selected for this question");
            }
            QuizAttemptAnswer ans = answerRepository.findByAttemptIdAndQuestionId(attempt.getId(), sq.id())
                    .orElseGet(() -> {
                        QuizAttemptAnswer fresh = new QuizAttemptAnswer();
                        fresh.setId(UUID.randomUUID().toString());
                        fresh.setAttempt(attempt);
                        fresh.setQuestionId(sq.id());
                        return fresh;
                    });
            ans.setSelectedOptionIdsJson(writeJson(selected));
            if (item.flaggedForReview() != null) ans.setFlaggedForReview(item.flaggedForReview());
            ans.setUpdatedAt(now);
            answerRepository.save(ans);
        }
        answerRepository.flush();
        attempt.setUpdatedAt(now);
        attemptRepository.save(attempt);
        return buildAttemptView(attempt);
    }

    @Override
    @Transactional
    public QuizAttemptResultResponse submitAttempt(String attemptId, String studentId) {
        QuizAttempt attempt = requireAttempt(attemptId);
        if (!attempt.getStudentId().equals(studentId)) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can only submit your own attempt");
        }
        // Idempotent: repeated submit returns already-graded result.
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            return buildResultResponse(attempt, true);
        }
        boolean autoExpired = Instant.now().isAfter(attempt.getExpiresAt());
        finalizeAttempt(attempt, autoExpired);
        return buildResultResponse(attempt, true);
    }

    @Override
    @Transactional
    public QuizAttemptResultResponse getAttemptResult(String attemptId, String actorId, String actorRole) {
        QuizAttempt attempt = requireAttempt(attemptId);
        boolean owner = attempt.getStudentId().equals(actorId);
        boolean staff = "ADMIN".equals(actorRole) || ("INSTRUCTOR".equals(actorRole) && isCourseOwner(attempt.getCourseId(), actorId));
        if (!owner && !staff) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot view this quiz result");
        }
        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS) {
            if (Instant.now().isAfter(attempt.getExpiresAt())) {
                finalizeAttempt(attempt, true);
            } else {
                throw new AssessmentException(HttpStatus.CONFLICT, "ATTEMPT_IN_PROGRESS",
                        "Submit the attempt before viewing results");
            }
        }
        return buildResultResponse(attempt, !staff);
    }

    @Override
    @Transactional
    public List<QuizAttemptSummaryResponse> getMyAttempts(String quizId, String studentId) {
        Quiz q = requireQuiz(quizId);
        requireEnrolledStudent(studentId, q.getCourseId());
        List<QuizAttempt> attempts = attemptRepository.findByQuizIdAndStudentIdOrderByAttemptNumberDesc(quizId, studentId);
        Instant now = Instant.now();
        for (QuizAttempt a : attempts) {
            if (a.getStatus() == AttemptStatus.IN_PROGRESS && now.isAfter(a.getExpiresAt())) {
                finalizeAttempt(a, true);
            }
        }
        return attempts.stream().map(a -> new QuizAttemptSummaryResponse(
                a.getId(), a.getAttemptNumber(), a.getStatus(), a.isAutoSubmitted(),
                a.getObtainedMarks(), a.getTotalMarks(), a.getPercentage(), a.getPassed(),
                a.getStartedAt(), a.getExpiresAt(), a.getSubmittedAt())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public QuizAnalyticsResponse getQuizAnalytics(String quizId, String actorId, String actorRole) {
        Quiz q = requireQuiz(quizId);
        requireCourseOwnership(q.getCourseId(), actorId, actorRole);
        List<QuizAttempt> all = attemptRepository.findByQuizIdOrderByStartedAtDesc(quizId);
        List<QuizAttempt> completed = all.stream().filter(a -> a.getStatus() != AttemptStatus.IN_PROGRESS).toList();
        long uniqueStudents = all.stream().map(QuizAttempt::getStudentId).distinct().count();
        long passedStudents = completed.stream().filter(a -> Boolean.TRUE.equals(a.getPassed()))
                .map(QuizAttempt::getStudentId).distinct().count();
        BigDecimal passRate = uniqueStudents == 0 ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(passedStudents * 100.0 / uniqueStudents).setScale(2, RoundingMode.HALF_UP);
        List<BigDecimal> pcts = completed.stream().map(QuizAttempt::getPercentage).filter(p -> p != null).toList();
        BigDecimal avg = pcts.isEmpty() ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : pcts.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(pcts.size()), 2, RoundingMode.HALF_UP);
        BigDecimal high = pcts.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        return new QuizAnalyticsResponse(quizId, all.size(), completed.size(), uniqueStudents, passedStudents, passRate, avg, high);
    }

    // ---------------- Auto-Evaluation ----------------

    private void finalizeAttempt(QuizAttempt attempt, boolean autoSubmitted) {
        QuizVersion ver = attempt.getQuizVersion();
        List<SnapshotQuestion> snapshot = readSnapshot(ver.getSnapshotJson());
        Map<String, QuizAttemptAnswer> ansMap = answerRepository.findByAttemptId(attempt.getId()).stream()
                .collect(Collectors.toMap(QuizAttemptAnswer::getQuestionId, x -> x));

        Instant now = Instant.now();
        BigDecimal obtained = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;

        for (SnapshotQuestion sq : snapshot) {
            total = total.add(sq.marks());
            Set<String> correctIds = sq.options().stream()
                    .filter(SnapshotOption::correct).map(SnapshotOption::id).collect(Collectors.toSet());
            QuizAttemptAnswer ans = ansMap.get(sq.id());
            Set<String> chosen = ans == null ? Set.of() : new HashSet<>(readStringList(ans.getSelectedOptionIdsJson()));
            boolean isCorrect = !chosen.isEmpty() && chosen.equals(correctIds);
            BigDecimal awarded = isCorrect ? sq.marks().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            obtained = obtained.add(awarded);

            if (ans == null) {
                ans = new QuizAttemptAnswer();
                ans.setId(UUID.randomUUID().toString());
                ans.setAttempt(attempt);
                ans.setQuestionId(sq.id());
                ans.setSelectedOptionIdsJson("[]");
            }
            ans.setCorrect(isCorrect);
            ans.setAwardedMarks(awarded);
            ans.setUpdatedAt(now);
            answerRepository.save(ans);
        }
        answerRepository.flush();

        BigDecimal pct = total.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : obtained.multiply(new BigDecimal("100")).divide(total, 2, RoundingMode.HALF_UP);
        boolean passed = pct.compareTo(ver.getPassingPercentage()) >= 0;

        attempt.setObtainedMarks(obtained.setScale(2, RoundingMode.HALF_UP));
        attempt.setTotalMarks(total.setScale(2, RoundingMode.HALF_UP));
        attempt.setPercentage(pct);
        attempt.setPassed(passed);
        attempt.setAutoSubmitted(autoSubmitted);
        attempt.setStatus(autoSubmitted ? AttemptStatus.EXPIRED : AttemptStatus.SUBMITTED);
        attempt.setSubmittedAt(now);
        attempt.setUpdatedAt(now);
        attemptRepository.saveAndFlush(attempt);

        boolean everPassed = attemptRepository.existsByQuizIdAndStudentIdAndPassedTrue(
                attempt.getQuiz().getId(), attempt.getStudentId());
        int totalAttempts = (int) attemptRepository.countByQuizIdAndStudentId(
                attempt.getQuiz().getId(), attempt.getStudentId());
        syncCoordinator.syncStudentStatus(
                attempt.getCourseId(), attempt.getStudentId(), attempt.getQuiz().getId(), "QUIZ",
                attempt.getStatus().name(), everPassed, pct, totalAttempts, everPassed ? now : null);
    }

    // ---------------- View & Result Builders (Strict Answer-Key Secrecy!) ----------------

    private QuizAttemptViewResponse buildAttemptView(QuizAttempt attempt) {
        Quiz q = attempt.getQuiz();
        QuizVersion ver = attempt.getQuizVersion();
        List<SnapshotQuestion> snapshot = readSnapshot(ver.getSnapshotJson());
        Map<String, SnapshotQuestion> qMap = snapshot.stream().collect(Collectors.toMap(SnapshotQuestion::id, x -> x));
        List<String> qOrder = readStringList(attempt.getQuestionOrderJson());
        Map<String, List<String>> optOrders = readMapList(attempt.getOptionOrdersJson());
        Map<String, QuizAttemptAnswer> ansMap = answerRepository.findByAttemptId(attempt.getId()).stream()
                .collect(Collectors.toMap(QuizAttemptAnswer::getQuestionId, x -> x));

        List<AttemptQuestionResponse> items = new ArrayList<>();
        for (String qId : qOrder) {
            SnapshotQuestion sq = qMap.get(qId);
            if (sq == null) continue;
            Map<String, SnapshotOption> oMap = sq.options().stream().collect(Collectors.toMap(SnapshotOption::id, x -> x));
            List<String> oIds = optOrders.getOrDefault(qId, sq.options().stream().map(SnapshotOption::id).toList());
            List<AttemptOptionResponse> opts = new ArrayList<>();
            for (String oId : oIds) {
                SnapshotOption so = oMap.get(oId);
                if (so != null) opts.add(new AttemptOptionResponse(so.id(), so.optionText())); // NO correct flag!
            }
            QuizAttemptAnswer saved = ansMap.get(qId);
            items.add(new AttemptQuestionResponse(
                    sq.id(), sq.questionText(), sq.questionType(), sq.marks(), opts,
                    saved == null ? List.of() : readStringList(saved.getSelectedOptionIdsJson()),
                    saved != null && saved.isFlaggedForReview()));
        }

        Instant now = Instant.now();
        long rem = Math.max(0, Duration.between(now, attempt.getExpiresAt()).getSeconds());
        return new QuizAttemptViewResponse(
                attempt.getId(), q.getId(), q.getTitle(), q.getInstructions(), q.getCourseId(),
                attempt.getAttemptNumber(), q.getMaxAttempts(), attempt.getStatus(),
                ver.getDurationMinutes(), ver.getTotalMarks(), ver.getPassingPercentage(),
                attempt.getStartedAt(), attempt.getExpiresAt(), now, rem, items);
    }

    private QuizAttemptResultResponse buildResultResponse(QuizAttempt attempt, boolean enforcePolicy) {
        Quiz q = attempt.getQuiz();
        QuizVersion ver = attempt.getQuizVersion();
        ReviewPolicy policy = q.getReviewPolicy();
        boolean reviewAllowed = !enforcePolicy
                || policy == ReviewPolicy.AFTER_SUBMISSION
                || (policy == ReviewPolicy.AFTER_PASS && Boolean.TRUE.equals(attempt.getPassed()));

        List<QuizResultQuestionReview> reviews = List.of();
        if (reviewAllowed) {
            List<SnapshotQuestion> snapshot = readSnapshot(ver.getSnapshotJson());
            Map<String, QuizAttemptAnswer> ansMap = answerRepository.findByAttemptId(attempt.getId()).stream()
                    .collect(Collectors.toMap(QuizAttemptAnswer::getQuestionId, x -> x));
            List<QuizResultQuestionReview> list = new ArrayList<>();
            for (SnapshotQuestion sq : snapshot) {
                QuizAttemptAnswer ans = ansMap.get(sq.id());
                List<String> correctIds = sq.options().stream().filter(SnapshotOption::correct).map(SnapshotOption::id).toList();
                list.add(new QuizResultQuestionReview(
                        sq.id(), sq.questionText(), sq.questionType(), sq.marks(),
                        ans != null ? ans.getAwardedMarks() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                        ans != null && Boolean.TRUE.equals(ans.getCorrect()),
                        ans != null ? readStringList(ans.getSelectedOptionIdsJson()) : List.of(),
                        correctIds, sq.explanation()));
            }
            reviews = list;
        }
        int used = (int) attemptRepository.countByQuizIdAndStudentId(q.getId(), attempt.getStudentId());
        return new QuizAttemptResultResponse(
                attempt.getId(), q.getId(), q.getTitle(), q.getCourseId(),
                attempt.getAttemptNumber(), q.getMaxAttempts(), Math.max(0, q.getMaxAttempts() - used),
                attempt.getStatus(), attempt.isAutoSubmitted(),
                attempt.getObtainedMarks(), attempt.getTotalMarks(), attempt.getPercentage(),
                ver.getPassingPercentage(), attempt.getPassed(), policy, reviewAllowed,
                attempt.getStartedAt(), attempt.getSubmittedAt(), reviews);
    }

    // ---------------- Helpers ----------------

    private List<QuestionOption> saveOptions(QuizQuestion qq, List<OptionInput> inputs) {
        List<QuestionOption> saved = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            QuestionOption opt = new QuestionOption();
            opt.setId(UUID.randomUUID().toString());
            opt.setQuestion(qq);
            opt.setOptionText(TextSanitizer.sanitizePlainText(inputs.get(i).optionText()));
            opt.setCorrect(inputs.get(i).correct());
            opt.setPosition(i + 1);
            saved.add(optionRepository.save(opt));
        }
        optionRepository.flush();
        return saved;
    }

    private void validateQuestion(QuestionRequest req) {
        if (req.options() == null || req.options().size() < 2) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_QUESTION", "At least 2 answer options are required");
        }
        long correctCount = req.options().stream().filter(OptionInput::correct).count();
        if (req.questionType() == QuestionType.TRUE_FALSE) {
            if (req.options().size() != 2 || correctCount != 1) {
                throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_QUESTION",
                        "TRUE_FALSE questions must have exactly 2 options and 1 correct answer");
            }
        } else if (req.questionType() == QuestionType.SINGLE_CHOICE) {
            if (correctCount != 1) {
                throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_QUESTION",
                        "SINGLE_CHOICE questions must have exactly 1 correct answer");
            }
        } else if (req.questionType() == QuestionType.MULTIPLE_CHOICE) {
            if (correctCount < 1) {
                throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_QUESTION",
                        "MULTIPLE_CHOICE questions must have at least 1 correct answer");
            }
        }
    }

    private Quiz requireQuiz(String id) {
        return quizRepository.findById(id)
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "QUIZ_NOT_FOUND", "Quiz not found"));
    }

    private QuizAttempt requireAttempt(String id) {
        return attemptRepository.findById(id)
                .orElseThrow(() -> new AssessmentException(HttpStatus.NOT_FOUND, "ATTEMPT_NOT_FOUND", "Quiz attempt not found"));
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
            throw new AssessmentException(HttpStatus.SERVICE_UNAVAILABLE, "COURSE_SERVICE_UNAVAILABLE", "Unable to verify course");
        }
    }

    private void requireCourseOwnership(String courseId, String actorId, String actorRole) {
        if ("ADMIN".equals(actorRole)) return;
        if (!"INSTRUCTOR".equals(actorRole) || !isCourseOwner(courseId, actorId)) {
            throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the owning instructor or admin can manage this quiz");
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
                throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_SECTION", "Section does not belong to this course");
            }
        } catch (AssessmentException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new AssessmentException(HttpStatus.SERVICE_UNAVAILABLE, "COURSE_SERVICE_UNAVAILABLE", "Unable to validate section");
        }
    }

    private void requireEnrolledStudent(String studentId, String courseId) {
        try {
            EnrollmentServiceClient.EnrollmentCheckDto check = enrollmentClient.checkEnrollment(studentId, courseId);
            if (check == null || !check.enrolled()) {
                throw new AssessmentException(HttpStatus.FORBIDDEN, "NOT_ENROLLED", "Active enrollment required for this quiz");
            }
        } catch (AssessmentException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new AssessmentException(HttpStatus.SERVICE_UNAVAILABLE, "ENROLLMENT_SERVICE_UNAVAILABLE", "Unable to verify enrollment");
        }
    }

    private String resolveStudentName(String studentId) {
        try {
            UserServiceClient.InternalUserDto u = userClient.getUser(studentId);
            if (u != null && StringUtils.hasText(u.fullName())) return u.fullName();
        } catch (RuntimeException ignored) {}
        return "LearnSphere Student";
    }

    private void validatePassingPct(BigDecimal pct) {
        if (pct.compareTo(BigDecimal.ZERO) < 0 || pct.compareTo(new BigDecimal("100")) > 0) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_PASSING_PERCENTAGE",
                    "Passing percentage must be between 0 and 100");
        }
    }

    private QuizResponse toQuizResponse(Quiz q, boolean includeQuestions) {
        List<QuizQuestion> qs = questionRepository.findByQuizIdOrderByPositionAsc(q.getId());
        BigDecimal total = qs.stream().map(QuizQuestion::getMarks).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        List<QuestionResponse> qResp = includeQuestions
                ? qs.stream().map(qq -> toQuestionResponse(qq, optionRepository.findByQuestionIdOrderByPositionAsc(qq.getId()))).toList()
                : List.of();
        return new QuizResponse(
                q.getId(), q.getCourseId(), q.getSectionId(), q.getInstructorId(),
                q.getTitle(), q.getDescription(), q.getInstructions(),
                q.getDurationMinutes(), q.getPassingPercentage(), q.getMaxAttempts(),
                q.isRequiredForCompletion(), q.isRandomizeQuestions(), q.isRandomizeOptions(),
                q.getReviewPolicy(), q.getStatus(), q.getCurrentVersionNumber(),
                qs.size(), total, q.getPublishedAt(), q.getCreatedAt(), q.getUpdatedAt(), qResp);
    }

    private QuestionResponse toQuestionResponse(QuizQuestion qq, List<QuestionOption> opts) {
        return new QuestionResponse(
                qq.getId(), qq.getQuiz().getId(), qq.getQuestionText(), qq.getQuestionType(),
                qq.getMarks(), qq.getExplanation(), qq.getPosition(),
                opts.stream().map(o -> new QuestionOptionResponse(o.getId(), o.getOptionText(), o.isCorrect(), o.getPosition())).toList());
    }

    private String writeJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    private List<SnapshotQuestion> readSnapshot(String json) {
        try { return objectMapper.readValue(json, new TypeReference<List<SnapshotQuestion>>() {}); } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    private List<String> readStringList(String json) {
        if (!StringUtils.hasText(json)) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<List<String>>() {}); } catch (Exception ex) { return List.of(); }
    }

    private Map<String, List<String>> readMapList(String json) {
        if (!StringUtils.hasText(json)) return new HashMap<>();
        try { return objectMapper.readValue(json, new TypeReference<Map<String, List<String>>>() {}); } catch (Exception ex) { return new HashMap<>(); }
    }

    private String blankToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
