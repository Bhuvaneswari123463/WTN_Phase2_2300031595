package com.learnsphere.enrollment.controller;

import com.learnsphere.enrollment.dto.request.ReviewReplyRequest;
import com.learnsphere.enrollment.dto.request.ReviewRequest;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.CourseReviewsPageResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ReviewResponse;
import com.learnsphere.enrollment.dto.response.PageResponse;
import com.learnsphere.enrollment.service.EnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/enrollments")
@Tag(name = "Course Reviews & Ratings", description = "Course ratings, student feedback, and instructor replies")
public class ReviewController {

    private final EnrollmentService enrollmentService;

    public ReviewController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @GetMapping("/courses/{courseId}/reviews")
    @Operation(summary = "Publicly list paginated course reviews with rating distribution")
    public ResponseEntity<CourseReviewsPageResponse> listCourseReviews(
            @PathVariable String courseId,
            @RequestParam(required = false) Integer rating,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return ResponseEntity.ok(enrollmentService.listCourseReviews(courseId, rating, page, size, sort));
    }

    @PostMapping("/courses/{courseId}/reviews")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Submit a course rating and review (enrolled students only)")
    public ResponseEntity<ReviewResponse> createReview(
            @PathVariable String courseId,
            @Valid @RequestBody ReviewRequest request,
            Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(enrollmentService.createReview(auth.getName(), courseId, request));
    }

    @PutMapping("/reviews/{reviewId}")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Edit own course review")
    public ResponseEntity<ReviewResponse> updateReview(
            @PathVariable String reviewId,
            @Valid @RequestBody ReviewRequest request,
            Authentication auth
    ) {
        return ResponseEntity.ok(enrollmentService.updateReview(auth.getName(), reviewId, request));
    }

    @DeleteMapping("/reviews/{reviewId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    @Operation(summary = "Delete own course review (or admin moderation)")
    public ResponseEntity<Void> deleteReview(@PathVariable String reviewId, Authentication auth) {
        enrollmentService.deleteReview(reviewId, auth.getName(), extractRole(auth));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reviews/{reviewId}/reply")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    @Operation(summary = "Post or update instructor reply to a course review")
    public ResponseEntity<ReviewResponse> replyToReview(
            @PathVariable String reviewId,
            @Valid @RequestBody ReviewReplyRequest request,
            Authentication auth
    ) {
        return ResponseEntity.ok(enrollmentService.replyToReview(auth.getName(), extractRole(auth), reviewId, request));
    }

    @GetMapping("/instructor/reviews")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "List reviews across courses owned by the authenticated instructor")
    public ResponseEntity<PageResponse<ReviewResponse>> instructorReviews(
            @RequestParam(required = false) String courseId,
            @RequestParam(required = false) Integer rating,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth
    ) {
        return ResponseEntity.ok(enrollmentService.listInstructorReviews(auth.getName(), courseId, rating, page, size));
    }

    private String extractRole(Authentication auth) {
        if (auth == null) {
            return "";
        }
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .findFirst()
                .orElse("");
    }
}
