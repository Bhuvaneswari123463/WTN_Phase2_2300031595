package com.learnsphere.certificate.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "course-service", configuration = FeignInternalKeyConfig.class)
public interface CourseServiceClient {

    @GetMapping("/internal/courses/{courseId}/summary")
    CourseSummaryDto getCourseSummary(@PathVariable("courseId") String courseId);

    @GetMapping("/internal/courses/{courseId}/ownership")
    CourseOwnershipDto checkOwnership(
            @PathVariable("courseId") String courseId,
            @RequestParam("instructorId") String instructorId);

    record CourseSummaryDto(
            boolean exists, String id, String title, String slug,
            String instructorId, String instructorName, String thumbnailUrl,
            String status, int sectionCount, int estimatedDurationMinutes) {}

    record CourseOwnershipDto(String courseId, String instructorId, boolean owner) {}
}
