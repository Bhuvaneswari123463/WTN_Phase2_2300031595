package com.learnsphere.enrollment.controller;

import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.AdminEnrollmentAnalyticsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.InstructorEnrollmentAnalyticsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentAnalyticsDtos.StudentEnrollmentAnalyticsResponse;
import com.learnsphere.enrollment.service.EnrollmentAnalyticsService;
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
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/enrollments/analytics")
@Tag(name = "Enrollment Analytics", description = "Role-scoped enrollment, progress, rating, and attention analytics")
public class EnrollmentAnalyticsController {

    private final EnrollmentAnalyticsService analyticsService;

    public EnrollmentAnalyticsController(EnrollmentAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Student personal learning analytics")
    public ResponseEntity<StudentEnrollmentAnalyticsResponse> myAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Authentication auth
    ) {
        return ResponseEntity.ok(analyticsService.getStudentAnalytics(auth.getName(), startDate, endDate));
    }

    @GetMapping("/instructor")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Instructor course enrollment & student performance analytics")
    public ResponseEntity<InstructorEnrollmentAnalyticsResponse> instructorAnalytics(
            @RequestParam(required = false) String courseId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Authentication auth
    ) {
        return ResponseEntity.ok(analyticsService.getInstructorAnalytics(auth.getName(), courseId, startDate, endDate));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Platform enrollment analytics (admin)")
    public ResponseEntity<AdminEnrollmentAnalyticsResponse> adminAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(analyticsService.getAdminAnalytics(startDate, endDate));
    }

    @GetMapping("/export/{scope}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Export formula-safe CSV for scope: me, instructor, or admin")
    public ResponseEntity<byte[]> exportCsv(
            @PathVariable String scope,
            @RequestParam(required = false) String courseId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Authentication auth
    ) {
        String role = extractRole(auth);
        String csv = analyticsService.exportCsv(scope, auth.getName(), role, courseId, startDate, endDate);
        String filename = "learnsphere-enrollments-" + scope.toLowerCase().replaceAll("[^a-z0-9-]", "") + ".csv";
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    private String extractRole(Authentication auth) {
        if (auth == null) return "";
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .findFirst()
                .orElse("");
    }
}
