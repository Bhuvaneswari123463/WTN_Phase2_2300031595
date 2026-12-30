package com.learnsphere.course.controller;

import com.learnsphere.course.dto.response.CourseAnalyticsResponse;
import com.learnsphere.course.service.CourseAnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/courses")
@Tag(name = "Course Analytics", description = "Instructor and administrator course analytics and CSV exports")
public class CourseAnalyticsController {

    private final CourseAnalyticsService analyticsService;

    public CourseAnalyticsController(CourseAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/admin/analytics")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Platform course analytics (admin)")
    public ResponseEntity<CourseAnalyticsResponse> adminAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(analyticsService.getAdminAnalytics(startDate, endDate));
    }

    @GetMapping("/admin/analytics/export")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Export platform courses CSV (admin)")
    public ResponseEntity<byte[]> exportAdminCourses(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        String csv = analyticsService.exportCoursesCsv(null, startDate, endDate);
        return csvResponse("learnsphere-courses-admin-analytics.csv", csv);
    }

    @GetMapping("/instructor/analytics")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Owned courses analytics (instructor)")
    public ResponseEntity<CourseAnalyticsResponse> instructorAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Authentication auth
    ) {
        return ResponseEntity.ok(analyticsService.getInstructorAnalytics(auth.getName(), startDate, endDate));
    }

    @GetMapping("/instructor/analytics/export")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Export owned courses CSV (instructor)")
    public ResponseEntity<byte[]> exportInstructorCourses(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Authentication auth
    ) {
        String csv = analyticsService.exportCoursesCsv(auth.getName(), startDate, endDate);
        return csvResponse("learnsphere-courses-instructor-analytics.csv", csv);
    }

    private ResponseEntity<byte[]> csvResponse(String filename, String csv) {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}
