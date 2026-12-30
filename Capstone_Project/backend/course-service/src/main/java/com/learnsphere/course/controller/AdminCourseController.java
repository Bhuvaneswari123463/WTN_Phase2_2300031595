package com.learnsphere.course.controller;

import com.learnsphere.course.dto.request.ModerateCourseRequest;
import com.learnsphere.course.dto.response.CourseResponse;
import com.learnsphere.course.dto.response.PageResponse;
import com.learnsphere.course.entity.CourseDifficulty;
import com.learnsphere.course.entity.CourseStatus;
import com.learnsphere.course.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/courses/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Courses", description = "Administrator course moderation and oversight")
public class AdminCourseController {

    private final CourseService courseService;

    public AdminCourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    @Operation(summary = "List all courses across statuses (admin only)")
    public ResponseEntity<PageResponse<CourseResponse>> listAll(
            @RequestParam(required = false) CourseStatus status,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) CourseDifficulty difficulty,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "updatedAt,desc") String sort
    ) {
        return ResponseEntity.ok(courseService.listAdminCourses(status, categoryId, difficulty, q, page, size, sort));
    }

    @PatchMapping("/{courseId}/moderate")
    @Operation(summary = "Moderate course publication status with audit note (admin only)")
    public ResponseEntity<CourseResponse> moderate(
            @PathVariable String courseId,
            Authentication auth,
            @Valid @RequestBody ModerateCourseRequest request
    ) {
        return ResponseEntity.ok(courseService.moderateCourse(courseId, auth.getName(), request));
    }
}
