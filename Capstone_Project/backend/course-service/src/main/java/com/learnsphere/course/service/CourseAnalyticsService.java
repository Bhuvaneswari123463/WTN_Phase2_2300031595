package com.learnsphere.course.service;

import com.learnsphere.course.dto.response.CourseAnalyticsResponse;
import com.learnsphere.course.dto.response.CourseAnalyticsResponse.CourseRatingItem;
import com.learnsphere.course.dto.response.CourseAnalyticsResponse.CourseSummaryItem;
import com.learnsphere.course.dto.response.CourseAnalyticsResponse.NamedCount;
import com.learnsphere.course.entity.Course;
import com.learnsphere.course.entity.CourseStatus;
import com.learnsphere.course.exception.CourseException;
import com.learnsphere.course.repository.CourseRepository;
import com.learnsphere.course.util.CsvExportUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseAnalyticsService {

    private final CourseRepository courseRepo;

    public CourseAnalyticsService(CourseRepository courseRepo) {
        this.courseRepo = courseRepo;
    }

    @Transactional(readOnly = true)
    public CourseAnalyticsResponse getAdminAnalytics(LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        List<Course> filtered = filterCourses(null, startDate, endDate);
        return buildAnalytics(filtered, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public CourseAnalyticsResponse getInstructorAnalytics(String instructorId, LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        List<Course> filtered = filterCourses(instructorId, startDate, endDate);
        return buildAnalytics(filtered, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public String exportCoursesCsv(String instructorId, LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        List<Course> filtered = filterCourses(instructorId, startDate, endDate);
        List<String> headers = List.of(
                "Course ID", "Title", "Instructor", "Category", "Difficulty",
                "Status", "Average Rating", "Rating Count", "Published Lessons", "Created At"
        );
        List<List<?>> rows = new ArrayList<>();
        for (Course c : filtered) {
            rows.add(List.of(
                    c.getId(),
                    c.getTitle(),
                    c.getInstructorName(),
                    c.getCategory() != null ? c.getCategory().getName() : "Uncategorized",
                    c.getDifficulty().name(),
                    c.getStatus().name(),
                    c.getAverageRating() != null ? c.getAverageRating() : BigDecimal.ZERO,
                    c.getRatingCount(),
                    c.getPublishedLessonCount(),
                    c.getCreatedAt() != null ? c.getCreatedAt().toString() : ""
            ));
        }
        return CsvExportUtil.toCsv(headers, rows);
    }

    private List<Course> filterCourses(String instructorId, LocalDate startDate, LocalDate endDate) {
        Instant from = startDate != null ? startDate.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant to = endDate != null ? endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        return courseRepo.findAll().stream()
                .filter(c -> instructorId == null || instructorId.equals(c.getInstructorId()))
                .filter(c -> inRange(c.getCreatedAt(), from, to))
                .sorted(Comparator.comparing(Course::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private CourseAnalyticsResponse buildAnalytics(List<Course> courses, LocalDate startDate, LocalDate endDate) {
        long published = 0, draft = 0, archived = 0, totalRatings = 0;
        BigDecimal weightedSum = BigDecimal.ZERO;
        Map<String, Long> categoryMap = new LinkedHashMap<>();
        Map<String, Long> difficultyMap = new LinkedHashMap<>();

        for (Course c : courses) {
            if (c.getStatus() == CourseStatus.PUBLISHED) published++;
            else if (c.getStatus() == CourseStatus.DRAFT) draft++;
            else if (c.getStatus() == CourseStatus.ARCHIVED) archived++;

            if (c.getRatingCount() > 0 && c.getAverageRating() != null) {
                weightedSum = weightedSum.add(c.getAverageRating().multiply(BigDecimal.valueOf(c.getRatingCount())));
                totalRatings += c.getRatingCount();
            }

            String cat = c.getCategory() != null ? c.getCategory().getName() : "Uncategorized";
            categoryMap.merge(cat, 1L, Long::sum);
            difficultyMap.merge(c.getDifficulty().name(), 1L, Long::sum);
        }

        BigDecimal avgRating = totalRatings > 0
                ? weightedSum.divide(BigDecimal.valueOf(totalRatings), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        List<CourseRatingItem> topRated = courses.stream()
                .filter(c -> c.getRatingCount() > 0)
                .sorted(Comparator.comparing(Course::getAverageRating, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Course::getRatingCount, Comparator.reverseOrder()))
                .limit(10)
                .map(c -> new CourseRatingItem(
                        c.getId(), c.getTitle(), c.getSlug(), c.getInstructorName(),
                        c.getCategory() != null ? c.getCategory().getName() : "Uncategorized",
                        c.getStatus().name(),
                        c.getAverageRating() != null ? c.getAverageRating() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                        c.getRatingCount(), c.getPublishedLessonCount()
                ))
                .toList();

        List<CourseSummaryItem> summaries = courses.stream()
                .map(c -> new CourseSummaryItem(
                        c.getId(), c.getTitle(), c.getSlug(),
                        c.getCategory() != null ? c.getCategory().getName() : "Uncategorized",
                        c.getDifficulty().name(), c.getStatus().name(),
                        c.getAverageRating() != null ? c.getAverageRating() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                        c.getRatingCount(), c.getPublishedLessonCount(),
                        c.getCreatedAt() != null ? c.getCreatedAt().toString() : null
                ))
                .toList();

        return new CourseAnalyticsResponse(
                courses.size(), published, draft, archived,
                avgRating, totalRatings,
                List.of(
                        new NamedCount("PUBLISHED", published),
                        new NamedCount("DRAFT", draft),
                        new NamedCount("ARCHIVED", archived)
                ),
                categoryMap.entrySet().stream().map(e -> new NamedCount(e.getKey(), e.getValue())).toList(),
                difficultyMap.entrySet().stream().map(e -> new NamedCount(e.getKey(), e.getValue())).toList(),
                topRated,
                summaries,
                startDate != null ? startDate.toString() : null,
                endDate != null ? endDate.toString() : null
        );
    }

    private void validateRange(LocalDate start, LocalDate end) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new CourseException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "startDate must not be after endDate");
        }
    }

    private boolean inRange(Instant ts, Instant from, Instant to) {
        if (ts == null) return from == null && to == null;
        if (from != null && ts.isBefore(from)) return false;
        if (to != null && !ts.isBefore(to)) return false;
        return true;
    }
}
