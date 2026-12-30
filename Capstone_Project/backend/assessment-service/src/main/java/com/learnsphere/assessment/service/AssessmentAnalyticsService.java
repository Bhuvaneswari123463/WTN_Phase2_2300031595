package com.learnsphere.assessment.service;

import com.learnsphere.assessment.dto.AssessmentAnalyticsDtos.AdminAssessmentAnalyticsResponse;
import com.learnsphere.assessment.dto.AssessmentAnalyticsDtos.AssignmentPerformancePoint;
import com.learnsphere.assessment.dto.AssessmentAnalyticsDtos.InstructorAssessmentAnalyticsResponse;
import com.learnsphere.assessment.dto.AssessmentAnalyticsDtos.NamedCount;
import com.learnsphere.assessment.dto.AssessmentAnalyticsDtos.QuizComparisonItem;
import com.learnsphere.assessment.dto.AssessmentAnalyticsDtos.QuizPerformancePoint;
import com.learnsphere.assessment.dto.AssessmentAnalyticsDtos.RecentAssessmentActivity;
import com.learnsphere.assessment.dto.AssessmentAnalyticsDtos.StudentAssessmentAnalyticsResponse;
import com.learnsphere.assessment.entity.AssessmentEnums.AssessmentStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.AttemptStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.SubmissionStatus;
import com.learnsphere.assessment.entity.Assignment;
import com.learnsphere.assessment.entity.AssignmentSubmission;
import com.learnsphere.assessment.entity.Quiz;
import com.learnsphere.assessment.entity.QuizAttempt;
import com.learnsphere.assessment.exception.AssessmentException;
import com.learnsphere.assessment.repository.AssignmentRepository;
import com.learnsphere.assessment.repository.AssignmentSubmissionRepository;
import com.learnsphere.assessment.repository.QuizAttemptRepository;
import com.learnsphere.assessment.repository.QuizRepository;
import com.learnsphere.assessment.util.CsvExportUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AssessmentAnalyticsService {

    private static final BigDecimal HUNDRED = new BigDecimal("100.00");

    private final AssignmentRepository assignmentRepo;
    private final AssignmentSubmissionRepository submissionRepo;
    private final QuizRepository quizRepo;
    private final QuizAttemptRepository attemptRepo;

    public AssessmentAnalyticsService(
            AssignmentRepository assignmentRepo,
            AssignmentSubmissionRepository submissionRepo,
            QuizRepository quizRepo,
            QuizAttemptRepository attemptRepo
    ) {
        this.assignmentRepo = assignmentRepo;
        this.submissionRepo = submissionRepo;
        this.quizRepo = quizRepo;
        this.attemptRepo = attemptRepo;
    }

    @Transactional(readOnly = true)
    public StudentAssessmentAnalyticsResponse getStudentAnalytics(String studentId, LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        Instant from = toStart(startDate);
        Instant to = toEndExclusive(endDate);

        List<AssignmentSubmission> subs = submissionRepo.findAll().stream()
                .filter(s -> studentId.equals(s.getStudentId()))
                .filter(s -> inRange(s.getSubmittedAt(), from, to))
                .sorted(Comparator.comparing(AssignmentSubmission::getSubmittedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        List<QuizAttempt> attempts = attemptRepo.findAll().stream()
                .filter(a -> studentId.equals(a.getStudentId()) && a.getStatus() != AttemptStatus.IN_PROGRESS)
                .filter(a -> inRange(a.getSubmittedAt() != null ? a.getSubmittedAt() : a.getStartedAt(), from, to))
                .sorted(Comparator.comparing(a -> a.getSubmittedAt() != null ? a.getSubmittedAt() : a.getStartedAt(),
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        long pending = 0, graded = 0, late = 0, revision = 0;
        Set<String> passedAssignmentIds = new HashSet<>();
        BigDecimal assignScoreSum = BigDecimal.ZERO;
        int assignScoreCount = 0;
        List<AssignmentPerformancePoint> assignPoints = new ArrayList<>();
        List<RecentAssessmentActivity> events = new ArrayList<>();

        for (AssignmentSubmission s : subs) {
            if (s.getStatus() == SubmissionStatus.SUBMITTED) pending++;
            else if (s.getStatus() == SubmissionStatus.LATE_SUBMITTED) { pending++; late++; }
            else if (s.getStatus() == SubmissionStatus.GRADED) graded++;
            else if (s.getStatus() == SubmissionStatus.RETURNED_FOR_REVISION) revision++;

            if (Boolean.TRUE.equals(s.getPassed())) passedAssignmentIds.add(s.getAssignment().getId());
            if (s.getPercentage() != null) {
                assignScoreSum = assignScoreSum.add(s.getPercentage());
                assignScoreCount++;
            }
            assignPoints.add(new AssignmentPerformancePoint(
                    s.getAssignment().getId(), s.getAssignment().getTitle(), s.getCourseId(),
                    safe(s.getPercentage()), s.getPassed(), s.getStatus().name(), iso(s.getSubmittedAt())
            ));
            events.add(new RecentAssessmentActivity(
                    "ASSIGNMENT_SUBMITTED", s.getCourseId(), s.getAssignment().getTitle(),
                    "Submitted attempt #" + s.getAttemptNumber() + " (" + s.getStatus().name() + ")",
                    iso(s.getSubmittedAt())
            ));
            if (s.getGradedAt() != null) {
                events.add(new RecentAssessmentActivity(
                        "ASSIGNMENT_GRADED", s.getCourseId(), s.getAssignment().getTitle(),
                        "Graded " + safe(s.getPercentage()) + "% (" + (Boolean.TRUE.equals(s.getPassed()) ? "Passed" : "Needs Revision") + ")",
                        iso(s.getGradedAt())
                ));
            }
        }

        Set<String> passedQuizIds = new HashSet<>();
        BigDecimal quizScoreSum = BigDecimal.ZERO;
        int quizScoreCount = 0;
        List<QuizPerformancePoint> quizPoints = new ArrayList<>();
        for (QuizAttempt a : attempts) {
            if (Boolean.TRUE.equals(a.getPassed())) passedQuizIds.add(a.getQuiz().getId());
            if (a.getPercentage() != null) {
                quizScoreSum = quizScoreSum.add(a.getPercentage());
                quizScoreCount++;
            }
            Instant ts = a.getSubmittedAt() != null ? a.getSubmittedAt() : a.getStartedAt();
            quizPoints.add(new QuizPerformancePoint(
                    a.getQuiz().getId(), a.getQuiz().getTitle(), a.getCourseId(),
                    a.getAttemptNumber(), safe(a.getPercentage()), a.getPassed(), iso(ts)
            ));
            events.add(new RecentAssessmentActivity(
                    "QUIZ_COMPLETED", a.getCourseId(), a.getQuiz().getTitle(),
                    "Attempt #" + a.getAttemptNumber() + ": " + safe(a.getPercentage()) + "% (" + (Boolean.TRUE.equals(a.getPassed()) ? "Passed" : "Not Passed") + ")",
                    iso(ts)
            ));
        }

        events.sort(Comparator.comparing(RecentAssessmentActivity::occurredAt, Comparator.nullsLast(Comparator.reverseOrder())));
        if (events.size() > 15) events = events.subList(0, 15);

        return new StudentAssessmentAnalyticsResponse(
                subs.size(),
                pending,
                graded,
                passedAssignmentIds.size(),
                assignScoreCount > 0 ? assignScoreSum.divide(BigDecimal.valueOf(assignScoreCount), 2, RoundingMode.HALF_UP) : zero(),
                attempts.size(),
                passedQuizIds.size(),
                quizScoreCount > 0 ? quizScoreSum.divide(BigDecimal.valueOf(quizScoreCount), 2, RoundingMode.HALF_UP) : zero(),
                assignPoints,
                quizPoints,
                List.of(
                        new NamedCount("SUBMITTED", subs.stream().filter(s -> s.getStatus() == SubmissionStatus.SUBMITTED).count()),
                        new NamedCount("LATE_SUBMITTED", late),
                        new NamedCount("GRADED", graded),
                        new NamedCount("RETURNED_FOR_REVISION", revision)
                ),
                events,
                startDate != null ? startDate.toString() : null,
                endDate != null ? endDate.toString() : null
        );
    }

    @Transactional(readOnly = true)
    public InstructorAssessmentAnalyticsResponse getInstructorAnalytics(
            String instructorId, String courseId, LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        Instant from = toStart(startDate);
        Instant to = toEndExclusive(endDate);
        String cid = StringUtils.hasText(courseId) ? courseId.trim() : null;

        List<Assignment> allAssignments = assignmentRepo.findAll();
        List<Quiz> allQuizzes = quizRepo.findAll();

        if (cid != null) {
            boolean ownsAssign = allAssignments.stream().anyMatch(a -> cid.equals(a.getCourseId()) && instructorId.equals(a.getInstructorId()));
            boolean ownsQuiz = allQuizzes.stream().anyMatch(q -> cid.equals(q.getCourseId()) && instructorId.equals(q.getInstructorId()));
            boolean otherOwnsAssign = allAssignments.stream().anyMatch(a -> cid.equals(a.getCourseId()) && !instructorId.equals(a.getInstructorId()));
            boolean otherOwnsQuiz = allQuizzes.stream().anyMatch(q -> cid.equals(q.getCourseId()) && !instructorId.equals(q.getInstructorId()));
            if (!ownsAssign && !ownsQuiz && (otherOwnsAssign || otherOwnsQuiz)) {
                throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not own this course's assessments");
            }
        }

        List<Assignment> assignments = allAssignments.stream()
                .filter(a -> instructorId.equals(a.getInstructorId()))
                .filter(a -> cid == null || cid.equals(a.getCourseId()))
                .toList();
        List<Quiz> quizzes = allQuizzes.stream()
                .filter(q -> instructorId.equals(q.getInstructorId()))
                .filter(q -> cid == null || cid.equals(q.getCourseId()))
                .toList();

        Set<String> assignmentIds = new HashSet<>();
        for (Assignment a : assignments) assignmentIds.add(a.getId());
        Set<String> quizIds = new HashSet<>();
        for (Quiz q : quizzes) quizIds.add(q.getId());

        List<AssignmentSubmission> subs = submissionRepo.findAll().stream()
                .filter(s -> assignmentIds.contains(s.getAssignment().getId()))
                .filter(s -> inRange(s.getSubmittedAt(), from, to))
                .toList();
        List<QuizAttempt> attempts = attemptRepo.findAll().stream()
                .filter(a -> quizIds.contains(a.getQuiz().getId()) && a.getStatus() != AttemptStatus.IN_PROGRESS)
                .filter(a -> inRange(a.getSubmittedAt() != null ? a.getSubmittedAt() : a.getStartedAt(), from, to))
                .toList();

        AggregateBlock agg = computeBlock(subs, attempts, quizzes);
        return new InstructorAssessmentAnalyticsResponse(
                cid, assignments.size(), quizzes.size(),
                subs.size(), agg.pending, agg.graded, agg.passedSubs, agg.assignPassRate,
                attempts.size(), agg.quizPassRate, agg.avgQuizScore,
                agg.statusDist, agg.quizComparison,
                startDate != null ? startDate.toString() : null,
                endDate != null ? endDate.toString() : null
        );
    }

    @Transactional(readOnly = true)
    public AdminAssessmentAnalyticsResponse getAdminAnalytics(LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        Instant from = toStart(startDate);
        Instant to = toEndExclusive(endDate);

        List<Assignment> assignments = assignmentRepo.findAll();
        List<Quiz> quizzes = quizRepo.findAll();
        List<AssignmentSubmission> subs = submissionRepo.findAll().stream()
                .filter(s -> inRange(s.getSubmittedAt(), from, to))
                .toList();
        List<QuizAttempt> attempts = attemptRepo.findAll().stream()
                .filter(a -> a.getStatus() != AttemptStatus.IN_PROGRESS)
                .filter(a -> inRange(a.getSubmittedAt() != null ? a.getSubmittedAt() : a.getStartedAt(), from, to))
                .toList();

        AggregateBlock agg = computeBlock(subs, attempts, quizzes);
        return new AdminAssessmentAnalyticsResponse(
                assignments.size(),
                assignments.stream().filter(a -> a.getStatus() == AssessmentStatus.PUBLISHED).count(),
                quizzes.size(),
                quizzes.stream().filter(q -> q.getStatus() == AssessmentStatus.PUBLISHED).count(),
                subs.size(), agg.pending, agg.graded, agg.assignPassRate,
                attempts.size(), agg.quizPassRate, agg.avgQuizScore,
                agg.statusDist, agg.quizComparison,
                startDate != null ? startDate.toString() : null,
                endDate != null ? endDate.toString() : null
        );
    }

    @Transactional(readOnly = true)
    public String exportCsv(String scope, String actorId, String role, String courseId, LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        return switch (scope.toLowerCase()) {
            case "me" -> {
                if (!"STUDENT".equals(role)) {
                    throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only students can export personal assessment analytics");
                }
                StudentAssessmentAnalyticsResponse data = getStudentAnalytics(actorId, startDate, endDate);
                List<List<?>> rows = new ArrayList<>();
                for (QuizPerformancePoint q : data.quizPerformance()) {
                    rows.add(List.of("QUIZ", q.title(), q.attemptNumber(), q.percentage(),
                            Boolean.TRUE.equals(q.passed()) ? "PASSED" : "NOT_PASSED",
                            q.submittedAt() != null ? q.submittedAt() : ""));
                }
                for (AssignmentPerformancePoint a : data.assignmentPerformance()) {
                    rows.add(List.of("ASSIGNMENT", a.title(), 1, a.percentage(),
                            Boolean.TRUE.equals(a.passed()) ? "PASSED" : a.status(),
                            a.submittedAt() != null ? a.submittedAt() : ""));
                }
                yield CsvExportUtil.toCsv(List.of("Type", "Title", "Attempt", "Percentage", "Outcome", "Submitted At"), rows);
            }
            case "instructor" -> {
                if (!"INSTRUCTOR".equals(role)) {
                    throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only instructors can export course assessment analytics");
                }
                InstructorAssessmentAnalyticsResponse data = getInstructorAnalytics(actorId, courseId, startDate, endDate);
                List<List<?>> rows = new ArrayList<>();
                for (QuizComparisonItem item : data.quizComparison()) {
                    rows.add(List.of(item.quizId(), item.title(), item.courseId(), item.attemptsCount(),
                            item.averagePercentage(), item.passRate()));
                }
                yield CsvExportUtil.toCsv(List.of("Quiz ID", "Title", "Course ID", "Attempts", "Avg Score %", "Pass Rate %"), rows);
            }
            case "admin" -> {
                if (!"ADMIN".equals(role)) {
                    throw new AssessmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only administrators can export platform assessment analytics");
                }
                AdminAssessmentAnalyticsResponse data = getAdminAnalytics(startDate, endDate);
                List<List<?>> rows = new ArrayList<>();
                for (QuizComparisonItem item : data.topQuizzes()) {
                    rows.add(List.of(item.quizId(), item.title(), item.courseId(), item.attemptsCount(),
                            item.averagePercentage(), item.passRate()));
                }
                yield CsvExportUtil.toCsv(List.of("Quiz ID", "Title", "Course ID", "Attempts", "Avg Score %", "Pass Rate %"), rows);
            }
            default -> throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_SCOPE", "Supported export scopes: me, instructor, admin");
        };
    }

    private AggregateBlock computeBlock(List<AssignmentSubmission> subs, List<QuizAttempt> attempts, List<Quiz> quizzes) {
        long submitted = 0, late = 0, graded = 0, revision = 0, passedSubs = 0;
        for (AssignmentSubmission s : subs) {
            if (s.getStatus() == SubmissionStatus.SUBMITTED) submitted++;
            else if (s.getStatus() == SubmissionStatus.LATE_SUBMITTED) late++;
            else if (s.getStatus() == SubmissionStatus.GRADED) graded++;
            else if (s.getStatus() == SubmissionStatus.RETURNED_FOR_REVISION) revision++;
            if (Boolean.TRUE.equals(s.getPassed())) passedSubs++;
        }
        long pending = submitted + late;
        BigDecimal assignPassRate = graded > 0
                ? BigDecimal.valueOf(passedSubs).multiply(HUNDRED).divide(BigDecimal.valueOf(graded), 2, RoundingMode.HALF_UP)
                : zero();

        long passedAttempts = 0;
        BigDecimal quizScoreSum = BigDecimal.ZERO;
        int quizScoreCount = 0;
        Map<String, List<QuizAttempt>> byQuiz = new HashMap<>();
        for (QuizAttempt a : attempts) {
            if (Boolean.TRUE.equals(a.getPassed())) passedAttempts++;
            if (a.getPercentage() != null) {
                quizScoreSum = quizScoreSum.add(a.getPercentage());
                quizScoreCount++;
            }
            byQuiz.computeIfAbsent(a.getQuiz().getId(), k -> new ArrayList<>()).add(a);
        }
        BigDecimal quizPassRate = !attempts.isEmpty()
                ? BigDecimal.valueOf(passedAttempts).multiply(HUNDRED).divide(BigDecimal.valueOf(attempts.size()), 2, RoundingMode.HALF_UP)
                : zero();
        BigDecimal avgQuizScore = quizScoreCount > 0
                ? quizScoreSum.divide(BigDecimal.valueOf(quizScoreCount), 2, RoundingMode.HALF_UP)
                : zero();

        List<QuizComparisonItem> quizComparison = new ArrayList<>();
        for (Quiz q : quizzes) {
            List<QuizAttempt> qa = byQuiz.getOrDefault(q.getId(), List.of());
            BigDecimal qAvg = zero();
            BigDecimal qPass = zero();
            if (!qa.isEmpty()) {
                BigDecimal sum = BigDecimal.ZERO;
                int cnt = 0;
                long passCnt = 0;
                for (QuizAttempt a : qa) {
                    if (a.getPercentage() != null) { sum = sum.add(a.getPercentage()); cnt++; }
                    if (Boolean.TRUE.equals(a.getPassed())) passCnt++;
                }
                if (cnt > 0) qAvg = sum.divide(BigDecimal.valueOf(cnt), 2, RoundingMode.HALF_UP);
                qPass = BigDecimal.valueOf(passCnt).multiply(HUNDRED).divide(BigDecimal.valueOf(qa.size()), 2, RoundingMode.HALF_UP);
            }
            quizComparison.add(new QuizComparisonItem(q.getId(), q.getTitle(), q.getCourseId(), qa.size(), qAvg, qPass));
        }
        quizComparison.sort(Comparator.comparingLong(QuizComparisonItem::attemptsCount).reversed());

        List<NamedCount> statusDist = List.of(
                new NamedCount("SUBMITTED", submitted),
                new NamedCount("LATE_SUBMITTED", late),
                new NamedCount("GRADED", graded),
                new NamedCount("RETURNED_FOR_REVISION", revision)
        );
        return new AggregateBlock(pending, graded, passedSubs, assignPassRate, quizPassRate, avgQuizScore, statusDist, quizComparison);
    }

    private void validateRange(LocalDate start, LocalDate end) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "startDate must not be after endDate");
        }
    }

    private Instant toStart(LocalDate d) { return d != null ? d.atStartOfDay(ZoneOffset.UTC).toInstant() : null; }
    private Instant toEndExclusive(LocalDate d) { return d != null ? d.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null; }
    private boolean inRange(Instant ts, Instant from, Instant to) {
        if (ts == null) return from == null && to == null;
        if (from != null && ts.isBefore(from)) return false;
        if (to != null && !ts.isBefore(to)) return false;
        return true;
    }
    private BigDecimal safe(BigDecimal b) { return b != null ? b : zero(); }
    private BigDecimal zero() { return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP); }
    private String iso(Instant i) { return i != null ? i.toString() : null; }

    private record AggregateBlock(
            long pending, long graded, long passedSubs, BigDecimal assignPassRate,
            BigDecimal quizPassRate, BigDecimal avgQuizScore,
            List<NamedCount> statusDist, List<QuizComparisonItem> quizComparison
    ) {}
}
