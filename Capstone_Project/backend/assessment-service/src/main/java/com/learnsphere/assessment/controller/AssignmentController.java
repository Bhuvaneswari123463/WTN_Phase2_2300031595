package com.learnsphere.assessment.controller;

import com.learnsphere.assessment.dto.request.AssessmentRequests.AssignmentRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.GradeSubmissionRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.RequestRevisionRequest;
import com.learnsphere.assessment.dto.response.AssessmentResponses.AssignmentResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.AssignmentStatisticsResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.CourseAssessmentAnalyticsResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.FileAttachmentResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.InstructorAssessmentStatsResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.MyAssignmentSummaryResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.PageResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.SubmissionResponse;
import com.learnsphere.assessment.entity.AssessmentEnums.SubmissionStatus;
import com.learnsphere.assessment.entity.AssessmentFile;
import com.learnsphere.assessment.service.AssignmentService;
import com.learnsphere.assessment.service.AssessmentStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.InputStream;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/api/assessments")
@Tag(name = "Assignments & Grading", description = "Assignment authoring, student submissions, MinIO files, and instructor grading")
public class AssignmentController {

    private final AssignmentService assignmentService;
    private final AssessmentStorageService storageService;

    public AssignmentController(AssignmentService assignmentService, AssessmentStorageService storageService) {
        this.assignmentService = assignmentService;
        this.storageService = storageService;
    }

    @PostMapping("/assignments")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    @Operation(summary = "Create a draft assignment")
    public ResponseEntity<AssignmentResponse> create(
            @Valid @RequestBody AssignmentRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assignmentService.createAssignment(auth.getName(), role(auth), request));
    }

    @GetMapping("/assignments/{assignmentId}")
    public ResponseEntity<AssignmentResponse> get(@PathVariable String assignmentId, Authentication auth) {
        return ResponseEntity.ok(assignmentService.getAssignment(assignmentId, auth.getName(), role(auth)));
    }

    @PutMapping("/assignments/{assignmentId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<AssignmentResponse> update(
            @PathVariable String assignmentId, @Valid @RequestBody AssignmentRequest request, Authentication auth) {
        return ResponseEntity.ok(assignmentService.updateAssignment(assignmentId, auth.getName(), role(auth), request));
    }

    @DeleteMapping("/assignments/{assignmentId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<Void> deleteDraft(@PathVariable String assignmentId, Authentication auth) {
        assignmentService.deleteDraftAssignment(assignmentId, auth.getName(), role(auth));
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/assignments/{assignmentId}/publish")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<AssignmentResponse> publish(@PathVariable String assignmentId, Authentication auth) {
        return ResponseEntity.ok(assignmentService.publishAssignment(assignmentId, auth.getName(), role(auth)));
    }

    @PatchMapping("/assignments/{assignmentId}/archive")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<AssignmentResponse> archive(@PathVariable String assignmentId, Authentication auth) {
        return ResponseEntity.ok(assignmentService.archiveAssignment(assignmentId, auth.getName(), role(auth)));
    }

    @PostMapping(value = "/assignments/{assignmentId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<FileAttachmentResponse> uploadAttachment(
            @PathVariable String assignmentId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assignmentService.uploadAssignmentAttachment(assignmentId, auth.getName(), role(auth), file, title));
    }

    @GetMapping("/courses/{courseId}/assignments")
    public ResponseEntity<List<AssignmentResponse>> listByCourse(@PathVariable String courseId, Authentication auth) {
        return ResponseEntity.ok(assignmentService.listCourseAssignments(courseId, auth.getName(), role(auth)));
    }

    @GetMapping("/courses/{courseId}/my-assignments")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<MyAssignmentSummaryResponse>> listMyByCourse(@PathVariable String courseId, Authentication auth) {
        return ResponseEntity.ok(assignmentService.listMyCourseAssignments(auth.getName(), courseId));
    }

    @PostMapping(value = "/assignments/{assignmentId}/submit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<SubmissionResponse> submitMultipart(
            @PathVariable String assignmentId,
            @RequestParam(value = "textAnswer", required = false) String textAnswer,
            @RequestParam(value = "files", required = false) List<MultipartFile> files,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assignmentService.submitAssignment(assignmentId, auth.getName(), textAnswer, files));
    }

    @PostMapping(value = "/assignments/{assignmentId}/submit", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<SubmissionResponse> submitJson(
            @PathVariable String assignmentId,
            @RequestBody java.util.Map<String, String> body,
            Authentication auth) {
        String text = body == null ? null : body.get("textAnswer");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assignmentService.submitAssignment(assignmentId, auth.getName(), text, List.of()));
    }

    @GetMapping("/assignments/{assignmentId}/my-submission")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<SubmissionResponse>> mySubmissions(@PathVariable String assignmentId, Authentication auth) {
        return ResponseEntity.ok(assignmentService.getMySubmissions(assignmentId, auth.getName()));
    }

    @GetMapping("/assignments/{assignmentId}/submissions")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<PageResponse<SubmissionResponse>> listSubmissions(
            @PathVariable String assignmentId,
            @RequestParam(required = false) SubmissionStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth) {
        return ResponseEntity.ok(assignmentService.listSubmissions(
                assignmentId, auth.getName(), role(auth), status, q, page, size));
    }

    @GetMapping("/submissions/{submissionId}")
    public ResponseEntity<SubmissionResponse> getSubmission(@PathVariable String submissionId, Authentication auth) {
        return ResponseEntity.ok(assignmentService.getSubmission(submissionId, auth.getName(), role(auth)));
    }

    @PatchMapping("/submissions/{submissionId}/grade")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<SubmissionResponse> grade(
            @PathVariable String submissionId,
            @Valid @RequestBody GradeSubmissionRequest request,
            Authentication auth) {
        return ResponseEntity.ok(assignmentService.gradeSubmission(submissionId, auth.getName(), role(auth), request));
    }

    @PostMapping("/submissions/{submissionId}/request-revision")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<SubmissionResponse> requestRevision(
            @PathVariable String submissionId,
            @Valid @RequestBody RequestRevisionRequest request,
            Authentication auth) {
        return ResponseEntity.ok(assignmentService.requestRevision(submissionId, auth.getName(), role(auth), request));
    }

    @GetMapping("/assignments/{assignmentId}/statistics")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<AssignmentStatisticsResponse> stats(@PathVariable String assignmentId, Authentication auth) {
        return ResponseEntity.ok(assignmentService.getAssignmentStatistics(assignmentId, auth.getName(), role(auth)));
    }

    @GetMapping("/courses/{courseId}/analytics")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<CourseAssessmentAnalyticsResponse> courseAnalytics(@PathVariable String courseId, Authentication auth) {
        return ResponseEntity.ok(assignmentService.getCourseAnalytics(courseId, auth.getName(), role(auth)));
    }

    @GetMapping("/instructor/statistics")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public ResponseEntity<InstructorAssessmentStatsResponse> instructorStats(Authentication auth) {
        return ResponseEntity.ok(assignmentService.getInstructorStats(auth.getName()));
    }

    @GetMapping("/files/{fileId}/download")
    public ResponseEntity<StreamingResponseBody> download(@PathVariable String fileId, Authentication auth) {
        AssessmentFile file = assignmentService.authorizeFileDownload(fileId, auth.getName(), role(auth));
        StreamingResponseBody body = out -> {
            try (InputStream is = storageService.openStream(file)) {
                is.transferTo(out);
            }
        };
        ContentDisposition disp = ContentDisposition.attachment().filename(file.getOriginalFilename()).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .contentLength(file.getFileSizeBytes())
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
