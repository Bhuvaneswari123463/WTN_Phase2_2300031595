package com.learnsphere.course.controller;

import com.learnsphere.course.dto.request.UpdateContentReadinessRequest;
import com.learnsphere.course.dto.request.UpdateRatingSummaryRequest;
import com.learnsphere.course.dto.response.InternalCourseSummaryResponse;
import com.learnsphere.course.service.CourseService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/courses")
public class InternalCourseController {

    private final CourseService courseService;

    public InternalCourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping("/{courseId}/summary")
    public ResponseEntity<InternalCourseSummaryResponse> summary(@PathVariable String courseId) {
        return ResponseEntity.ok(courseService.getInternalSummary(courseId));
    }

    @GetMapping("/{courseId}/exists")
    public ResponseEntity<Map<String, Object>> exists(@PathVariable String courseId) {
        InternalCourseSummaryResponse s = courseService.getInternalSummary(courseId);
        return ResponseEntity.ok(Map.of(
                "exists", s.exists(),
                "status", s.status() == null ? "" : s.status().name()
        ));
    }

    @GetMapping("/{courseId}/ownership")
    public ResponseEntity<Map<String, Object>> ownership(
            @PathVariable String courseId,
            @RequestParam String instructorId
    ) {
        return ResponseEntity.ok(Map.of(
                "courseId", courseId,
                "instructorId", instructorId,
                "owner", courseService.isOwner(courseId, instructorId)
        ));
    }

    @GetMapping("/{courseId}/sections/{sectionId}/validate")
    public ResponseEntity<Map<String, Object>> validateSection(
            @PathVariable String courseId,
            @PathVariable String sectionId
    ) {
        return ResponseEntity.ok(Map.of(
                "courseId", courseId,
                "sectionId", sectionId,
                "valid", courseService.isValidSection(courseId, sectionId)
        ));
    }

    @PutMapping("/{courseId}/rating-summary")
    public ResponseEntity<Void> updateRatingSummary(
            @PathVariable String courseId,
            @Valid @RequestBody UpdateRatingSummaryRequest request
    ) {
        courseService.updateRatingSummary(courseId, request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{courseId}/content-readiness")
    public ResponseEntity<Void> updateContentReadiness(
            @PathVariable String courseId,
            @Valid @RequestBody UpdateContentReadinessRequest request
    ) {
        courseService.updateContentReadiness(courseId, request);
        return ResponseEntity.noContent().build();
    }
}
