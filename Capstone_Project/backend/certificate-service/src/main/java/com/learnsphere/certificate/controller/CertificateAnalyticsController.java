package com.learnsphere.certificate.controller;

import com.learnsphere.certificate.dto.CertificateAnalyticsDtos.CertificateAnalyticsResponse;
import com.learnsphere.certificate.service.CertificateAnalyticsService;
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
@RequestMapping("/api/certificates/analytics")
@Tag(name = "Certificate Analytics", description = "Certificate issuance, revocation trends, and CSV exports")
public class CertificateAnalyticsController {

    private final CertificateAnalyticsService analyticsService;

    public CertificateAnalyticsController(CertificateAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Student personal certificate analytics")
    public ResponseEntity<CertificateAnalyticsResponse> myAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Authentication auth
    ) {
        return ResponseEntity.ok(analyticsService.getStudentAnalytics(auth.getName(), startDate, endDate));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Platform certificate analytics (admin)")
    public ResponseEntity<CertificateAnalyticsResponse> adminAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(analyticsService.getAdminAnalytics(startDate, endDate));
    }

    @GetMapping("/export/{scope}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Export formula-safe CSV for scope: me or admin")
    public ResponseEntity<byte[]> exportCsv(
            @PathVariable String scope,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Authentication auth
    ) {
        String csv = analyticsService.exportCsv(scope, auth.getName(), role(auth), startDate, endDate);
        String filename = "learnsphere-certificates-" + scope.toLowerCase().replaceAll("[^a-z0-9-]", "") + ".csv";
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    private String role(Authentication auth) {
        if (auth == null) return "";
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .findFirst()
                .orElse("");
    }
}
