package com.learnsphere.course.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.learnsphere.course.dto.response.CourseAnalyticsResponse;
import com.learnsphere.course.entity.Category;
import com.learnsphere.course.entity.Course;
import com.learnsphere.course.entity.CourseDifficulty;
import com.learnsphere.course.entity.CourseStatus;
import com.learnsphere.course.exception.CourseException;
import com.learnsphere.course.repository.CourseRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class CourseAnalyticsServiceTest {

    @Test
    void computesWeightedRatingAndScopesInstructor() {
        CourseRepository repo = mock(CourseRepository.class);
        Category cat = new Category();
        cat.setName("Programming");

        Course c1 = new Course();
        c1.setId("c1");
        c1.setTitle("+Java Course");
        c1.setSlug("java");
        c1.setInstructorId("i1");
        c1.setInstructorName("Inst 1");
        c1.setCategory(cat);
        c1.setDifficulty(CourseDifficulty.BEGINNER);
        c1.setStatus(CourseStatus.PUBLISHED);
        c1.setAverageRating(new BigDecimal("5.00"));
        c1.setRatingCount(3);
        c1.setCreatedAt(Instant.parse("2026-12-20T00:00:00Z"));

        Course c2 = new Course();
        c2.setId("c2");
        c2.setTitle("Python Draft");
        c2.setSlug("python");
        c2.setInstructorId("i2");
        c2.setInstructorName("Inst 2");
        c2.setCategory(cat);
        c2.setDifficulty(CourseDifficulty.INTERMEDIATE);
        c2.setStatus(CourseStatus.DRAFT);
        c2.setAverageRating(new BigDecimal("3.00"));
        c2.setRatingCount(1);
        c2.setCreatedAt(Instant.parse("2026-12-21T00:00:00Z"));

        when(repo.findAll()).thenReturn(List.of(c1, c2));

        CourseAnalyticsService svc = new CourseAnalyticsService(repo);
        CourseAnalyticsResponse admin = svc.getAdminAnalytics(null, null);
        assertEquals(2, admin.totalCourses());
        assertEquals(new BigDecimal("4.50"), admin.averageRating());
        assertEquals(4, admin.totalRatings());

        CourseAnalyticsResponse inst1 = svc.getInstructorAnalytics("i1", null, null);
        assertEquals(1, inst1.totalCourses());
        assertEquals(1, inst1.publishedCourses());

        String csv = svc.exportCoursesCsv("i1", null, null);
        assertTrue(csv.contains("'+Java Course"));
    }

    @Test
    void rejectsBadRangeAndHandlesZeroRatings() {
        CourseRepository repo = mock(CourseRepository.class);
        when(repo.findAll()).thenReturn(List.of());
        CourseAnalyticsService svc = new CourseAnalyticsService(repo);

        assertThrows(CourseException.class, () ->
                svc.getAdminAnalytics(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 5)));
        assertEquals(new BigDecimal("0.00"), svc.getAdminAnalytics(null, null).averageRating());
    }
}
