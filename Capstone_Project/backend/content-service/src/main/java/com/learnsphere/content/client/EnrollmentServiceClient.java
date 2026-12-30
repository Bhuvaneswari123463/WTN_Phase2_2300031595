package com.learnsphere.content.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "enrollment-service", configuration = FeignInternalKeyConfig.class)
public interface EnrollmentServiceClient {

    @GetMapping("/internal/enrollments/check")
    EnrollmentCheckDto checkEnrollment(
            @RequestParam("studentId") String studentId,
            @RequestParam("courseId") String courseId);

    @PutMapping("/internal/enrollments/courses/{courseId}/lessons/sync")
    void syncCourseLessons(
            @PathVariable("courseId") String courseId,
            @RequestBody SyncLessonsPayload payload);

    record EnrollmentCheckDto(boolean enrolled, String enrollmentId, String status) {}

    record SyncLessonsPayload(List<LessonEntry> lessons) {}

    record LessonEntry(String lessonId, boolean requiredForCompletion, boolean published) {}
}
