package com.learnsphere.enrollment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.AdminEnrollmentAnalyticsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.InstructorEnrollmentAnalyticsResponse;
import com.learnsphere.enrollment.entity.CourseReview;
import com.learnsphere.enrollment.entity.Enrollment;
import com.learnsphere.enrollment.entity.EnrollmentStatus;
import com.learnsphere.enrollment.exception.EnrollmentException;
import com.learnsphere.enrollment.repository.CourseReviewRepository;
import com.learnsphere.enrollment.repository.EnrollmentRepository;
import com.learnsphere.enrollment.repository.LessonProgressRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnrollmentAnalyticsServiceTest {

    private Enrollment enrollment(String id, String studentId, String name, String courseId,
                                  String instructorId, EnrollmentStatus status, String prog, Instant enrolledAt, Instant lastAt) {
        Enrollment e = new Enrollment();
        e.setId(id);
        e.setStudentId(studentId);
        e.setStudentName(name);
        e.setCourseId(courseId);
        e.setCourseTitleSnapshot("Java 101");
        e.setInstructorId(instructorId);
        e.setInstructorNameSnapshot("Dr. Priya");
        e.setStatus(status);
        e.setProgressPercentage(new BigDecimal(prog));
        e.setLessonProgressPercentage(new BigDecimal(prog));
        e.setEnrolledAt(enrolledAt);
        e.setLastAccessedAt(lastAt);
        if (status == EnrollmentStatus.COMPLETED) e.setCompletedAt(lastAt);
        return e;
    }

    @Test
    void excludesCancelledFromCompletionRateAndFlagsAttentionStudents() {
        EnrollmentRepository eRepo = mock(EnrollmentRepository.class);
        LessonProgressRepository pRepo = mock(LessonProgressRepository.class);
        CourseReviewRepository rRepo = mock(CourseReviewRepository.class);

        Instant now = Instant.now();
        Enrollment e1 = enrollment("e1", "s1", "Rohan", "c1", "i1", EnrollmentStatus.COMPLETED, "100.00", now.minus(Duration.ofDays(2)), now);
        Enrollment e2 = enrollment("e2", "s2", "=Evil", "c1", "i1", EnrollmentStatus.ACTIVE, "20.00", now.minus(Duration.ofDays(10)), now.minus(Duration.ofDays(9)));
        Enrollment e3 = enrollment("e3", "s3", "Cancelled", "c1", "i1", EnrollmentStatus.CANCELLED, "0.00", now.minus(Duration.ofDays(5)), now);

        CourseReview r = new CourseReview();
        r.setCourseId("c1");
        r.setRating(5);
        r.setActive(true);
        r.setCreatedAt(now);

        when(eRepo.findAll()).thenReturn(List.of(e1, e2, e3));
        when(rRepo.findAll()).thenReturn(List.of(r));
        when(pRepo.findAll()).thenReturn(List.of());

        EnrollmentAnalyticsService svc = new EnrollmentAnalyticsService(eRepo, pRepo, rRepo);
        AdminEnrollmentAnalyticsResponse admin = svc.getAdminAnalytics(null, null);

        assertEquals(3, admin.totalEnrollments());
        assertEquals(new BigDecimal("50.00"), admin.completionRate());
        assertEquals(new BigDecimal("60.00"), admin.averageProgress());
        assertEquals(new BigDecimal("5.00"), admin.averageRating());

        InstructorEnrollmentAnalyticsResponse inst = svc.getInstructorAnalytics("i1", "c1", null, null);
        assertEquals(1, inst.studentsRequiringAttention().size());
        assertEquals("s2", inst.studentsRequiringAttention().get(0).studentId());

        String csv = svc.exportCsv("instructor", "i1", "INSTRUCTOR", "c1", null, null);
        assertTrue(csv.contains("'=Evil"));

        assertThrows(EnrollmentException.class, () ->
                svc.getInstructorAnalytics("i2", "c1", null, null));
        assertThrows(EnrollmentException.class, () ->
                svc.exportCsv("admin", "s1", "STUDENT", null, null, null));
    }

    @Test
    void handlesZeroDenominatorsAndInvalidDates() {
        EnrollmentRepository eRepo = mock(EnrollmentRepository.class);
        LessonProgressRepository pRepo = mock(LessonProgressRepository.class);
        CourseReviewRepository rRepo = mock(CourseReviewRepository.class);
        when(eRepo.findAll()).thenReturn(List.of());
        when(rRepo.findAll()).thenReturn(List.of());

        EnrollmentAnalyticsService svc = new EnrollmentAnalyticsService(eRepo, pRepo, rRepo);
        AdminEnrollmentAnalyticsResponse empty = svc.getAdminAnalytics(null, null);
        assertEquals(new BigDecimal("0.00"), empty.completionRate());
        assertEquals(new BigDecimal("0.00"), empty.averageProgress());
        assertThrows(EnrollmentException.class, () ->
                svc.getAdminAnalytics(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1)));
    }
}
