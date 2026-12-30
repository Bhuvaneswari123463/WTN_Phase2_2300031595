package com.learnsphere.course.controller;

import com.learnsphere.course.dto.request.CourseRequest;
import com.learnsphere.course.dto.request.ReorderSectionsRequest;
import com.learnsphere.course.dto.request.SectionRequest;
import com.learnsphere.course.dto.response.CourseResponse;
import com.learnsphere.course.dto.response.PageResponse;
import com.learnsphere.course.dto.response.PublicationHistoryResponse;
import com.learnsphere.course.dto.response.PublicationReadinessResponse;
import com.learnsphere.course.dto.response.SectionResponse;
import com.learnsphere.course.entity.CourseDifficulty;
import com.learnsphere.course.entity.CourseStatus;
import com.learnsphere.course.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
@RequestMapping("/api/courses")
@Tag(name = "Courses", description = "Public catalog, instructor authoring, lifecycle, and curriculum sections")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    @Operation(summary = "Search, filter, sort, and paginate published courses")
    public ResponseEntity<PageResponse<CourseResponse>> searchCatalog(
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) CourseDifficulty difficulty,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "publishedAt,desc") String sort
    ) {
        return ResponseEntity.ok(courseService.searchPublicCatalog(categoryId, difficulty, language, q, page, size, sort));
    }

    @GetMapping("/instructor/me")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "List courses owned by the authenticated instructor")
    public ResponseEntity<PageResponse<CourseResponse>> myCourses(
            Authentication auth,
            @RequestParam(required = false) CourseStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "updatedAt,desc") String sort
    ) {
        return ResponseEntity.ok(courseService.listInstructorCourses(auth.getName(), status, q, page, size, sort));
    }

    @GetMapping("/{idOrSlug}")
    @Operation(summary = "Get course detail (published for public; draft/archived for owner or admin)")
    public ResponseEntity<CourseResponse> getCourseDetail(
            @PathVariable String idOrSlug,
            Authentication auth
    ) {
        return ResponseEntity.ok(courseService.getCourseDetail(idOrSlug, userId(auth), role(auth)));
    }

    @PostMapping
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Create a new DRAFT course (requires approved, active instructor)")
    public ResponseEntity<CourseResponse> createCourse(
            Authentication auth,
            @Valid @RequestBody CourseRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.createCourse(auth.getName(), request));
    }

    @PutMapping("/{courseId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @Operation(summary = "Update course metadata, outcomes, and prerequisites")
    public ResponseEntity<CourseResponse> updateCourse(
            @PathVariable String courseId,
            Authentication auth,
            @Valid @RequestBody CourseRequest request
    ) {
        return ResponseEntity.ok(courseService.updateCourse(courseId, auth.getName(), role(auth), request));
    }

    @DeleteMapping("/{courseId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @Operation(summary = "Delete an eligible DRAFT course")
    public ResponseEntity<Void> deleteDraftCourse(@PathVariable String courseId, Authentication auth) {
        courseService.deleteDraftCourse(courseId, auth.getName(), role(auth));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{courseId}/readiness")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @Operation(summary = "Evaluate course publication readiness")
    public ResponseEntity<PublicationReadinessResponse> readiness(@PathVariable String courseId, Authentication auth) {
        return ResponseEntity.ok(courseService.evaluateReadiness(courseId, auth.getName(), role(auth)));
    }

    @PostMapping("/{courseId}/publish")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @Operation(summary = "Publish a ready course (requires approved active instructor)")
    public ResponseEntity<CourseResponse> publish(@PathVariable String courseId, Authentication auth) {
        return ResponseEntity.ok(courseService.publishCourse(courseId, auth.getName(), role(auth)));
    }

    @PostMapping("/{courseId}/archive")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @Operation(summary = "Archive a course")
    public ResponseEntity<CourseResponse> archive(@PathVariable String courseId, Authentication auth) {
        return ResponseEntity.ok(courseService.archiveCourse(courseId, auth.getName(), role(auth)));
    }

    @GetMapping("/{courseId}/history")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @Operation(summary = "Get course publication history")
    public ResponseEntity<List<PublicationHistoryResponse>> history(@PathVariable String courseId, Authentication auth) {
        return ResponseEntity.ok(courseService.getPublicationHistory(courseId, auth.getName(), role(auth)));
    }

    // ---- Sections ----

    @GetMapping("/{courseId}/sections")
    @Operation(summary = "List curriculum sections for a course")
    public ResponseEntity<List<SectionResponse>> listSections(@PathVariable String courseId, Authentication auth) {
        return ResponseEntity.ok(courseService.listSections(courseId, userId(auth), role(auth)));
    }

    @PostMapping("/{courseId}/sections")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @Operation(summary = "Add a curriculum section")
    public ResponseEntity<SectionResponse> addSection(
            @PathVariable String courseId,
            Authentication auth,
            @Valid @RequestBody SectionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(courseService.addSection(courseId, auth.getName(), role(auth), request));
    }

    @PutMapping("/{courseId}/sections/{sectionId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @Operation(summary = "Update a curriculum section")
    public ResponseEntity<SectionResponse> updateSection(
            @PathVariable String courseId,
            @PathVariable String sectionId,
            Authentication auth,
            @Valid @RequestBody SectionRequest request
    ) {
        return ResponseEntity.ok(courseService.updateSection(courseId, sectionId, auth.getName(), role(auth), request));
    }

    @DeleteMapping("/{courseId}/sections/{sectionId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @Operation(summary = "Delete a curriculum section and compact positions")
    public ResponseEntity<Void> deleteSection(
            @PathVariable String courseId,
            @PathVariable String sectionId,
            Authentication auth
    ) {
        courseService.deleteSection(courseId, sectionId, auth.getName(), role(auth));
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{courseId}/sections/reorder")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @Operation(summary = "Reorder curriculum sections atomically")
    public ResponseEntity<List<SectionResponse>> reorderSections(
            @PathVariable String courseId,
            Authentication auth,
            @Valid @RequestBody ReorderSectionsRequest request
    ) {
        return ResponseEntity.ok(courseService.reorderSections(courseId, auth.getName(), role(auth), request));
    }

    private String userId(Authentication auth) {
        return auth == null ? null : auth.getName();
    }

    private String role(Authentication auth) {
        if (auth == null) {
            return null;
        }
        return auth.getAuthorities().stream()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .findFirst()
                .orElse(null);
    }
}
