package com.learnsphere.enrollment.client;

import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "course-service", configuration = FeignInternalKeyConfig.class)
public interface CourseServiceClient {

    @GetMapping("/internal/courses/{courseId}/summary")
    CourseSummaryDto getCourseSummary(@PathVariable("courseId") String courseId);

    @GetMapping("/internal/courses/{courseId}/ownership")
    CourseOwnershipDto checkOwnership(
            @PathVariable("courseId") String courseId,
            @RequestParam("instructorId") String instructorId);

    @PutMapping("/internal/courses/{courseId}/rating-summary")
    void updateRatingSummary(
            @PathVariable("courseId") String courseId,
            @RequestBody RatingSummaryPayload payload);

    record CourseSummaryDto(
            boolean exists,
            String id,
            String title,
            String slug,
            String instructorId,
            String instructorName,
            String thumbnailUrl,
            String status,
            int sectionCount,
            int estimatedDurationMinutes
    ) {
    }

    record CourseOwnershipDto(
            String courseId,
            String instructorId,
            boolean owner
    ) {
    }

    record RatingSummaryPayload(
            BigDecimal averageRating,
            int ratingCount
    ) {
    }
}
