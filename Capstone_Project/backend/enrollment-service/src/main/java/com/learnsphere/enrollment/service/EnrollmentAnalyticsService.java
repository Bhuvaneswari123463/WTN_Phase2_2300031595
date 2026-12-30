package com.learnsphere.enrollment.service;

import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.ActivityPoint;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.AdminEnrollmentAnalyticsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.AttentionStudentItem;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.CourseEnrollmentMetric;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.CourseProgressItem;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.DailyTrendPoint;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.InstructorEnrollmentAnalyticsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.NamedCount;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.RecentActivityItem;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.StudentEnrollmentAnalyticsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.StudentPerformanceRow;
import com.learnsphere.enrollment.entity.CourseReview;
import com.learnsphere.enrollment.entity.Enrollment;
import com.learnsphere.enrollment.entity.EnrollmentStatus;
import com.learnsphere.enrollment.entity.LessonProgress;
import com.learnsphere.enrollment.exception.EnrollmentException;
import com.learnsphere.enrollment.repository.CourseReviewRepository;
import com.learnsphere.enrollment.repository.EnrollmentRepository;
import com.learnsphere.enrollment.repository.LessonProgressRepository;
import com.learnsphere.enrollment.util.CsvExportUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class EnrollmentAnalyticsService {

    public static final String COMPLETION_FORMULA = "COMPLETED / (ACTIVE + COMPLETED) * 100 (CANCELLED excluded)";
    private static final BigDecimal HUNDRED = new BigDecimal("100.00");
    private static final BigDecimal ATTENTION_PROGRESS_THRESHOLD = new BigDecimal("50.00");
    private static final long ATTENTION_INACTIVE_DAYS = 7L;

    private final EnrollmentRepository enrollmentRepo;
    private final LessonProgressRepository progressRepo;
    private final CourseReviewRepository reviewRepo;

    public EnrollmentAnalyticsService(
            EnrollmentRepository enrollmentRepo,
            LessonProgressRepository progressRepo,
            CourseReviewRepository reviewRepo
    ) {
        this.enrollmentRepo = enrollmentRepo;
        this.progressRepo = progressRepo;
        this.reviewRepo = reviewRepo;
    }

    @Transactional(readOnly = true)
    public StudentEnrollmentAnalyticsResponse getStudentAnalytics(String studentId, LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        Instant from = toStart(startDate);
        Instant to = toEndExclusive(endDate);

        List<Enrollment> enrollments = enrollmentRepo.findAll().stream()
                .filter(e -> studentId.equals(e.getStudentId()))
                .filter(e -> inRange(e.getEnrolledAt(), from, to))
                .sorted(Comparator.comparing(Enrollment::getEnrolledAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        long active = 0, completed = 0, cancelled = 0;
        int compLessons = 0, totLessons = 0, compAssign = 0, totAssign = 0, compQuiz = 0, totQuiz = 0;
        BigDecimal progressSum = BigDecimal.ZERO;
        int nonCancelledCount = 0;

        List<CourseProgressItem> courseProgress = new ArrayList<>();
        List<RecentActivityItem> activities = new ArrayList<>();
        Set<String> enrollmentIds = new HashSet<>();

        for (Enrollment e : enrollments) {
            enrollmentIds.add(e.getId());
            if (e.getStatus() == EnrollmentStatus.ACTIVE) active++;
            else if (e.getStatus() == EnrollmentStatus.COMPLETED) completed++;
            else if (e.getStatus() == EnrollmentStatus.CANCELLED) cancelled++;

            if (e.getStatus() != EnrollmentStatus.CANCELLED) {
                progressSum = progressSum.add(safe(e.getProgressPercentage()));
                nonCancelledCount++;
                compLessons += e.getCompletedLessonsCount();
                totLessons += e.getTotalLessonsSnapshot();
                compAssign += e.getCompletedAssignmentsCount();
                totAssign += e.getTotalAssignmentsSnapshot();
                compQuiz += e.getCompletedQuizzesCount();
                totQuiz += e.getTotalQuizzesSnapshot();
            }

            courseProgress.add(new CourseProgressItem(
                    e.getId(), e.getCourseId(), e.getCourseTitleSnapshot(), e.getInstructorNameSnapshot(),
                    e.getStatus().name(), safe(e.getProgressPercentage()), safe(e.getLessonProgressPercentage()),
                    e.getCompletedLessonsCount(), e.getTotalLessonsSnapshot(),
                    e.getCompletedAssignmentsCount(), e.getTotalAssignmentsSnapshot(),
                    e.getCompletedQuizzesCount(), e.getTotalQuizzesSnapshot(),
                    iso(e.getEnrolledAt()), iso(e.getLastAccessedAt()), iso(e.getCompletedAt())
            ));

            if (e.getEnrolledAt() != null) {
                activities.add(new RecentActivityItem(
                        "ENROLLMENT", e.getCourseId(), e.getCourseTitleSnapshot(),
                        "Enrolled in " + e.getCourseTitleSnapshot(), iso(e.getEnrolledAt())
                ));
            }
            if (e.getCompletedAt() != null) {
                activities.add(new RecentActivityItem(
                        "COURSE_COMPLETED", e.getCourseId(), e.getCourseTitleSnapshot(),
                        "Completed " + e.getCourseTitleSnapshot(), iso(e.getCompletedAt())
                ));
            }
        }

        Map<String, Enrollment> enrollmentMap = new HashMap<>();
        for (Enrollment e : enrollments) enrollmentMap.put(e.getId(), e);

        Map<String, Long> lessonsByDay = new TreeMap<>();
        if (!enrollmentIds.isEmpty()) {
            List<LessonProgress> allProgress = progressRepo.findAll().stream()
                    .filter(lp -> lp.isCompleted() && lp.getCompletedAt() != null && enrollmentIds.contains(lp.getEnrollment().getId()))
                    .filter(lp -> inRange(lp.getCompletedAt(), from, to))
                    .toList();
            for (LessonProgress lp : allProgress) {
                String day = lp.getCompletedAt().atZone(ZoneOffset.UTC).toLocalDate().toString();
                lessonsByDay.merge(day, 1L, Long::sum);
                Enrollment e = enrollmentMap.get(lp.getEnrollment().getId());
                if (e != null) {
                    activities.add(new RecentActivityItem(
                            "LESSON_COMPLETED", e.getCourseId(), e.getCourseTitleSnapshot(),
                            "Completed a lesson in " + e.getCourseTitleSnapshot(), iso(lp.getCompletedAt())
                    ));
                }
            }
        }

        activities.sort(Comparator.comparing(RecentActivityItem::occurredAt, Comparator.nullsLast(Comparator.reverseOrder())));
        List<RecentActivityItem> recent = activities.size() > 15 ? activities.subList(0, 15) : activities;

        BigDecimal avgProgress = nonCancelledCount > 0
                ? progressSum.divide(BigDecimal.valueOf(nonCancelledCount), 2, RoundingMode.HALF_UP)
                : zero();

        return new StudentEnrollmentAnalyticsResponse(
                enrollments.size(), active, completed, cancelled, avgProgress,
                compLessons, totLessons, compAssign, totAssign, compQuiz, totQuiz,
                courseProgress,
                lessonsByDay.entrySet().stream().map(en -> new ActivityPoint(en.getKey(), en.getValue())).toList(),
                List.of(
                        new NamedCount("ACTIVE", active),
                        new NamedCount("COMPLETED", completed),
                        new NamedCount("CANCELLED", cancelled)
                ),
                List.of(
                        new NamedCount("Lessons Done", compLessons),
                        new NamedCount("Lessons Remaining", Math.max(0, totLessons - compLessons)),
                        new NamedCount("Assignments Done", compAssign),
                        new NamedCount("Assignments Remaining", Math.max(0, totAssign - compAssign)),
                        new NamedCount("Quizzes Done", compQuiz),
                        new NamedCount("Quizzes Remaining", Math.max(0, totQuiz - compQuiz))
                ),
                recent,
                startDate != null ? startDate.toString() : null,
                endDate != null ? endDate.toString() : null
        );
    }

    @Transactional(readOnly = true)
    public InstructorEnrollmentAnalyticsResponse getInstructorAnalytics(
            String instructorId, String courseId, LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        Instant from = toStart(startDate);
        Instant to = toEndExclusive(endDate);

        String normalizedCourseId = StringUtils.hasText(courseId) ? courseId.trim() : null;

        List<Enrollment> ownedAll = enrollmentRepo.findAll().stream()
                .filter(e -> instructorId.equals(e.getInstructorId()))
                .toList();

        if (normalizedCourseId != null) {
            boolean ownsAny = ownedAll.stream().anyMatch(e -> normalizedCourseId.equals(e.getCourseId()));
            boolean otherOwns = !ownsAny && enrollmentRepo.findAll().stream()
                    .anyMatch(e -> normalizedCourseId.equals(e.getCourseId()) && !instructorId.equals(e.getInstructorId()));
            if (otherOwns) {
                throw new EnrollmentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                        "You do not have permission to view analytics for this course");
            }
        }

        List<Enrollment> filtered = ownedAll.stream()
                .filter(e -> normalizedCourseId == null || normalizedCourseId.equals(e.getCourseId()))
                .filter(e -> inRange(e.getEnrolledAt(), from, to))
                .toList();

        Set<String> courseIds = new HashSet<>();
        for (Enrollment e : ownedAll) {
            if (normalizedCourseId == null || normalizedCourseId.equals(e.getCourseId())) {
                courseIds.add(e.getCourseId());
            }
        }
        List<CourseReview> reviews = reviewRepo.findAll().stream()
                .filter(r -> r.isActive() && courseIds.contains(r.getCourseId()))
                .filter(r -> inRange(r.getCreatedAt(), from, to))
                .toList();

        AggregateCore core = computeCore(filtered, reviews);
        List<CourseEnrollmentMetric> byCourse = buildCourseMetrics(ownedAll.stream()
                .filter(e -> inRange(e.getEnrolledAt(), from, to)).toList(), reviews);

        List<StudentPerformanceRow> performanceRows = filtered.stream()
                .sorted(Comparator.comparing(Enrollment::getEnrolledAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(e -> new StudentPerformanceRow(
                        e.getId(), e.getStudentId(), e.getStudentName(), e.getCourseId(), e.getCourseTitleSnapshot(),
                        iso(e.getEnrolledAt()), safe(e.getLessonProgressPercentage()),
                        e.getCompletedLessonsCount(), e.getTotalLessonsSnapshot(),
                        e.getCompletedAssignmentsCount(), e.getTotalAssignmentsSnapshot(),
                        e.getCompletedQuizzesCount(), e.getTotalQuizzesSnapshot(),
                        safe(e.getProgressPercentage()), e.getStatus().name(),
                        iso(e.getLastAccessedAt()), iso(e.getCompletedAt())
                ))
                .toList();

        Instant staleCutoff = Instant.now().minus(Duration.ofDays(ATTENTION_INACTIVE_DAYS));
        List<AttentionStudentItem> attention = new ArrayList<>();
        for (Enrollment e : filtered) {
            if (e.getStatus() != EnrollmentStatus.ACTIVE) continue;
            BigDecimal prog = safe(e.getProgressPercentage());
            Instant lastAct = e.getLastAccessedAt() != null ? e.getLastAccessedAt() : e.getEnrolledAt();
            boolean lowProgress = prog.compareTo(ATTENTION_PROGRESS_THRESHOLD) < 0;
            boolean inactive = lastAct != null && lastAct.isBefore(staleCutoff);
            if (lowProgress || inactive) {
                String reason = lowProgress && inactive
                        ? "Progress below 50% and inactive for over 7 days"
                        : lowProgress
                                ? "Progress below 50%"
                                : "No recorded activity in over 7 days";
                attention.add(new AttentionStudentItem(
                        e.getId(), e.getStudentId(), e.getStudentName(),
                        e.getCourseId(), e.getCourseTitleSnapshot(),
                        prog, iso(e.getLastAccessedAt()), reason
                ));
            }
        }

        return new InstructorEnrollmentAnalyticsResponse(
                normalizedCourseId,
                filtered.size(),
                core.uniqueStudents,
                core.active,
                core.completed,
                core.cancelled,
                core.completionRate,
                core.averageProgress,
                core.averageRating,
                reviews.size(),
                COMPLETION_FORMULA,
                core.trend,
                byCourse,
                core.progressDistribution,
                core.ratingDistribution,
                performanceRows,
                attention,
                startDate != null ? startDate.toString() : null,
                endDate != null ? endDate.toString() : null
        );
    }

    @Transactional(readOnly = true)
    public AdminEnrollmentAnalyticsResponse getAdminAnalytics(LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        Instant from = toStart(startDate);
        Instant to = toEndExclusive(endDate);

        List<Enrollment> filtered = enrollmentRepo.findAll().stream()
                .filter(e -> inRange(e.getEnrolledAt(), from, to))
                .toList();
        List<CourseReview> reviews = reviewRepo.findAll().stream()
                .filter(r -> r.isActive() && inRange(r.getCreatedAt(), from, to))
                .toList();

        AggregateCore core = computeCore(filtered, reviews);
        List<CourseEnrollmentMetric> topCourses = buildCourseMetrics(filtered, reviews).stream()
                .sorted(Comparator.comparingLong(CourseEnrollmentMetric::totalEnrollments).reversed())
                .limit(10)
                .toList();

        return new AdminEnrollmentAnalyticsResponse(
                filtered.size(),
                core.uniqueStudents,
                core.active,
                core.completed,
                core.cancelled,
                core.completionRate,
                core.averageProgress,
                core.averageRating,
                reviews.size(),
                COMPLETION_FORMULA,
                core.trend,
                List.of(
                        new NamedCount("ACTIVE", core.active),
                        new NamedCount("COMPLETED", core.completed),
                        new NamedCount("CANCELLED", core.cancelled)
                ),
                core.progressDistribution,
                core.ratingDistribution,
                topCourses,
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
                    throw new EnrollmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only students can export personal enrollment analytics");
                }
                StudentEnrollmentAnalyticsResponse data = getStudentAnalytics(actorId, startDate, endDate);
                List<List<?>> rows = new ArrayList<>();
                for (CourseProgressItem item : data.courseProgress()) {
                    rows.add(List.of(
                            item.courseId(), item.courseTitle(), item.instructorName(), item.status(),
                            item.progressPercentage(), item.lessonProgressPercentage(),
                            item.completedLessons() + "/" + item.totalLessons(),
                            item.completedAssignments() + "/" + item.totalAssignments(),
                            item.completedQuizzes() + "/" + item.totalQuizzes(),
                            item.enrolledAt() != null ? item.enrolledAt() : "",
                            item.completedAt() != null ? item.completedAt() : ""
                    ));
                }
                yield CsvExportUtil.toCsv(
                        List.of("Course ID", "Course Title", "Instructor", "Status", "Progress %", "Lesson Progress %",
                                "Lessons", "Assignments", "Quizzes", "Enrolled At", "Completed At"),
                        rows
                );
            }
            case "instructor" -> {
                if (!"INSTRUCTOR".equals(role)) {
                    throw new EnrollmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only instructors can export course learner analytics");
                }
                InstructorEnrollmentAnalyticsResponse data = getInstructorAnalytics(actorId, courseId, startDate, endDate);
                List<List<?>> rows = new ArrayList<>();
                for (StudentPerformanceRow r : data.studentPerformance()) {
                    rows.add(List.of(
                            r.studentId(), r.studentName(), r.courseTitle(), r.status(),
                            r.overallProgressPercentage(), r.lessonProgressPercentage(),
                            r.completedLessons() + "/" + r.totalLessons(),
                            r.completedAssignments() + "/" + r.totalAssignments(),
                            r.completedQuizzes() + "/" + r.totalQuizzes(),
                            r.enrolledAt() != null ? r.enrolledAt() : "",
                            r.completedAt() != null ? r.completedAt() : ""
                    ));
                }
                yield CsvExportUtil.toCsv(
                        List.of("Student ID", "Student Name", "Course Title", "Status", "Overall Progress %",
                                "Lesson Progress %", "Lessons", "Assignments", "Quizzes", "Enrolled At", "Completed At"),
                        rows
                );
            }
            case "admin" -> {
                if (!"ADMIN".equals(role)) {
                    throw new EnrollmentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only administrators can export platform enrollment analytics");
                }
                AdminEnrollmentAnalyticsResponse data = getAdminAnalytics(startDate, endDate);
                List<List<?>> rows = new ArrayList<>();
                for (CourseEnrollmentMetric m : data.topCourses()) {
                    rows.add(List.of(
                            m.courseId(), m.courseTitle(), m.totalEnrollments(), m.activeStudents(),
                            m.completedStudents(), m.cancelledEnrollments(), m.averageProgress(),
                            m.completionRate(), m.averageRating(), m.reviewCount()
                    ));
                }
                yield CsvExportUtil.toCsv(
                        List.of("Course ID", "Course Title", "Total Enrollments", "Active", "Completed",
                                "Cancelled", "Avg Progress %", "Completion Rate %", "Avg Rating", "Review Count"),
                        rows
                );
            }
            default -> throw new EnrollmentException(HttpStatus.BAD_REQUEST, "INVALID_SCOPE", "Supported export scopes: me, instructor, admin");
        };
    }

    private AggregateCore computeCore(List<Enrollment> enrollments, List<CourseReview> reviews) {
        Set<String> uniqueStudents = new HashSet<>();
        long active = 0, completed = 0, cancelled = 0;
        BigDecimal progressSum = BigDecimal.ZERO;
        int eligibleForAvg = 0;
        long b0 = 0, b25 = 0, b50 = 0, b75 = 0, b100 = 0;
        Map<String, long[]> trendMap = new TreeMap<>();

        for (Enrollment e : enrollments) {
            uniqueStudents.add(e.getStudentId());
            if (e.getStatus() == EnrollmentStatus.ACTIVE) active++;
            else if (e.getStatus() == EnrollmentStatus.COMPLETED) completed++;
            else if (e.getStatus() == EnrollmentStatus.CANCELLED) cancelled++;

            if (e.getStatus() != EnrollmentStatus.CANCELLED) {
                BigDecimal p = safe(e.getProgressPercentage());
                progressSum = progressSum.add(p);
                eligibleForAvg++;
                double pd = p.doubleValue();
                if (pd >= 100.0) b100++;
                else if (pd >= 75.0) b75++;
                else if (pd >= 50.0) b50++;
                else if (pd >= 25.0) b25++;
                else b0++;
            }

            if (e.getEnrolledAt() != null) {
                String day = e.getEnrolledAt().atZone(ZoneOffset.UTC).toLocalDate().toString();
                trendMap.computeIfAbsent(day, k -> new long[2])[0]++;
            }
            if (e.getCompletedAt() != null) {
                String day = e.getCompletedAt().atZone(ZoneOffset.UTC).toLocalDate().toString();
                trendMap.computeIfAbsent(day, k -> new long[2])[1]++;
            }
        }

        long completionDenom = active + completed;
        BigDecimal completionRate = completionDenom > 0
                ? BigDecimal.valueOf(completed).multiply(HUNDRED).divide(BigDecimal.valueOf(completionDenom), 2, RoundingMode.HALF_UP)
                : zero();
        BigDecimal avgProgress = eligibleForAvg > 0
                ? progressSum.divide(BigDecimal.valueOf(eligibleForAvg), 2, RoundingMode.HALF_UP)
                : zero();

        long[] stars = new long[6];
        long ratingSum = 0;
        for (CourseReview r : reviews) {
            int val = Math.max(1, Math.min(5, r.getRating()));
            stars[val]++;
            ratingSum += val;
        }
        BigDecimal avgRating = !reviews.isEmpty()
                ? BigDecimal.valueOf(ratingSum).divide(BigDecimal.valueOf(reviews.size()), 2, RoundingMode.HALF_UP)
                : zero();

        List<DailyTrendPoint> trend = trendMap.entrySet().stream()
                .map(en -> new DailyTrendPoint(en.getKey(), en.getValue()[0], en.getValue()[1]))
                .toList();

        List<NamedCount> progressDist = List.of(
                new NamedCount("0-24%", b0),
                new NamedCount("25-49%", b25),
                new NamedCount("50-74%", b50),
                new NamedCount("75-99%", b75),
                new NamedCount("100%", b100)
        );
        List<NamedCount> ratingDist = List.of(
                new NamedCount("5 Stars", stars[5]),
                new NamedCount("4 Stars", stars[4]),
                new NamedCount("3 Stars", stars[3]),
                new NamedCount("2 Stars", stars[2]),
                new NamedCount("1 Star", stars[1])
        );

        return new AggregateCore(
                uniqueStudents.size(), active, completed, cancelled,
                completionRate, avgProgress, avgRating, trend, progressDist, ratingDist
        );
    }

    private List<CourseEnrollmentMetric> buildCourseMetrics(List<Enrollment> enrollments, List<CourseReview> reviews) {
        Map<String, List<Enrollment>> byCourse = new LinkedHashMap<>();
        for (Enrollment e : enrollments) {
            byCourse.computeIfAbsent(e.getCourseId(), k -> new ArrayList<>()).add(e);
        }
        Map<String, List<CourseReview>> reviewsByCourse = new HashMap<>();
        for (CourseReview r : reviews) {
            reviewsByCourse.computeIfAbsent(r.getCourseId(), k -> new ArrayList<>()).add(r);
        }

        List<CourseEnrollmentMetric> result = new ArrayList<>();
        for (Map.Entry<String, List<Enrollment>> entry : byCourse.entrySet()) {
            String cid = entry.getKey();
            List<Enrollment> list = entry.getValue();
            String title = list.get(0).getCourseTitleSnapshot();
            long active = 0, completed = 0, cancelled = 0;
            BigDecimal sumProg = BigDecimal.ZERO;
            int nonCancelled = 0;
            for (Enrollment e : list) {
                if (e.getStatus() == EnrollmentStatus.ACTIVE) active++;
                else if (e.getStatus() == EnrollmentStatus.COMPLETED) completed++;
                else if (e.getStatus() == EnrollmentStatus.CANCELLED) cancelled++;
                if (e.getStatus() != EnrollmentStatus.CANCELLED) {
                    sumProg = sumProg.add(safe(e.getProgressPercentage()));
                    nonCancelled++;
                }
            }
            BigDecimal avgProg = nonCancelled > 0
                    ? sumProg.divide(BigDecimal.valueOf(nonCancelled), 2, RoundingMode.HALF_UP) : zero();
            long denom = active + completed;
            BigDecimal compRate = denom > 0
                    ? BigDecimal.valueOf(completed).multiply(HUNDRED).divide(BigDecimal.valueOf(denom), 2, RoundingMode.HALF_UP) : zero();
            List<CourseReview> cReviews = reviewsByCourse.getOrDefault(cid, List.of());
            BigDecimal avgRating = !cReviews.isEmpty()
                    ? BigDecimal.valueOf(cReviews.stream().mapToLong(CourseReview::getRating).sum())
                            .divide(BigDecimal.valueOf(cReviews.size()), 2, RoundingMode.HALF_UP)
                    : zero();
            result.add(new CourseEnrollmentMetric(
                    cid, title, list.size(), active, completed, cancelled, avgProg, compRate, avgRating, cReviews.size()
            ));
        }
        return result;
    }

    private void validateRange(LocalDate start, LocalDate end) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new EnrollmentException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "startDate must not be after endDate");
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

    private record AggregateCore(
            long uniqueStudents, long active, long completed, long cancelled,
            BigDecimal completionRate, BigDecimal averageProgress, BigDecimal averageRating,
            List<DailyTrendPoint> trend, List<NamedCount> progressDistribution, List<NamedCount> ratingDistribution
    ) {}
}
