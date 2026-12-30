package com.learnsphere.certificate.controller;

import com.learnsphere.certificate.dto.CertificateDtos.AdminCertificateStatsResponse;
import com.learnsphere.certificate.dto.CertificateDtos.CertificateEligibilityResponse;
import com.learnsphere.certificate.dto.CertificateDtos.CertificateResponse;
import com.learnsphere.certificate.dto.CertificateDtos.IssueCertificateRequest;
import com.learnsphere.certificate.dto.CertificateDtos.PageResponse;
import com.learnsphere.certificate.dto.CertificateDtos.PublicVerificationResponse;
import com.learnsphere.certificate.dto.CertificateDtos.RevokeCertificateRequest;
import com.learnsphere.certificate.entity.Certificate;
import com.learnsphere.certificate.entity.Certificate.Status;
import com.learnsphere.certificate.exception.CertificateException;
import com.learnsphere.certificate.service.CertificateService;
import com.learnsphere.certificate.service.CertificateStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.InputStream;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/api/certificates")
@Tag(name = "Certificates", description = "Eligibility verification, PDFBox + QR generation, MinIO storage, and public verification")
public class CertificateController {

    private final CertificateService certificateService;
    private final CertificateStorageService storageService;

    public CertificateController(CertificateService certificateService, CertificateStorageService storageService) {
        this.certificateService = certificateService;
        this.storageService = storageService;
    }

    @GetMapping("/eligibility/{courseId}")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Check certificate eligibility (optionally auto-issuing when eligible)")
    public ResponseEntity<CertificateEligibilityResponse> eligibility(
            @PathVariable String courseId,
            @RequestParam(defaultValue = "false") boolean autoIssue,
            Authentication auth) {
        return ResponseEntity.ok(certificateService.checkEligibility(auth.getName(), courseId, autoIssue));
    }

    @PostMapping("/issue")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    @Operation(summary = "Idempotently issue a certificate when completion criteria are satisfied")
    public ResponseEntity<CertificateResponse> issue(
            @Valid @RequestBody IssueCertificateRequest request, Authentication auth) {
        String r = role(auth);
        String targetStudentId = "ADMIN".equals(r) && StringUtils.hasText(request.studentId())
                ? request.studentId().trim()
                : auth.getName();
        if (!"ADMIN".equals(r) && StringUtils.hasText(request.studentId()) && !request.studentId().equals(auth.getName())) {
            throw new CertificateException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Students can only request certificates for themselves");
        }
        CertificateService.IssueResult res = certificateService.issueCertificate(auth.getName(), r, targetStudentId, request.courseId().trim());
        return ResponseEntity.status(res.created() ? HttpStatus.CREATED : HttpStatus.OK).body(res.certificate());
    }

    @GetMapping("/my-certificates")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<PageResponse<CertificateResponse>> myCertificates(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth) {
        return ResponseEntity.ok(certificateService.listMyCertificates(auth.getName(), page, size));
    }

    @GetMapping("/courses/{courseId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<PageResponse<CertificateResponse>> courseCertificates(
            @PathVariable String courseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth) {
        return ResponseEntity.ok(certificateService.listCourseCertificates(courseId, auth.getName(), role(auth), page, size));
    }

    @GetMapping("/verify/{identifier}")
    @Operation(summary = "Publicly verify a certificate by verification code or certificate number")
    public ResponseEntity<PublicVerificationResponse> verify(@PathVariable String identifier) {
        PublicVerificationResponse res = certificateService.verifyPublic(identifier);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<CertificateResponse>> adminList(
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(certificateService.listAdminCertificates(status, q, page, size));
    }

    @GetMapping("/admin/statistics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminCertificateStatsResponse> adminStats() {
        return ResponseEntity.ok(certificateService.getAdminStats());
    }

    @PatchMapping("/admin/{certificateId}/revoke")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CertificateResponse> revoke(
            @PathVariable String certificateId,
            @Valid @RequestBody RevokeCertificateRequest request,
            Authentication auth) {
        return ResponseEntity.ok(certificateService.revokeCertificate(certificateId, auth.getName(), role(auth), request));
    }

    @GetMapping("/{certificateId}")
    public ResponseEntity<CertificateResponse> get(@PathVariable String certificateId, Authentication auth) {
        return ResponseEntity.ok(certificateService.getCertificate(certificateId, auth.getName(), role(auth)));
    }

    @GetMapping("/{certificateId}/download")
    public ResponseEntity<StreamingResponseBody> download(@PathVariable String certificateId, Authentication auth) {
        Certificate cert = certificateService.authorizePdfDownload(certificateId, auth.getName(), role(auth));
        StreamingResponseBody body = out -> {
            try (InputStream is = storageService.openPdf(cert)) {
                is.transferTo(out);
            }
        };
        ContentDisposition disp = ContentDisposition.attachment()
                .filename(cert.getCertificateNumber() + ".pdf").build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(cert.getPdfSizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, disp.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(body);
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
