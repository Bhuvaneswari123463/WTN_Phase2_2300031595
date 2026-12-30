package com.learnsphere.content.service.impl;

import com.learnsphere.content.client.CourseServiceClient;
import com.learnsphere.content.client.EnrollmentServiceClient;
import com.learnsphere.content.entity.ContentSyncQueue;
import com.learnsphere.content.entity.Lesson;
import com.learnsphere.content.repository.ContentSyncQueueRepository;
import com.learnsphere.content.repository.LessonRepository;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * One-way projection pusher to CourseService (readiness + thumbnail) and EnrollmentService
 * (authoritative lesson registry). Guarantees zero circular synchronous dependencies with retry outbox.
 */
@Component
public class ContentSyncCoordinator {

    private static final Logger log = LoggerFactory.getLogger(ContentSyncCoordinator.class);
    public static final String SYNC_COURSE_READINESS = "COURSE_READINESS";
    public static final String SYNC_ENROLLMENT_LESSONS = "ENROLLMENT_LESSONS";

    private final LessonRepository lessonRepository;
    private final ContentSyncQueueRepository syncQueueRepository;
    private final CourseServiceClient courseServiceClient;
    private final EnrollmentServiceClient enrollmentServiceClient;

    public ContentSyncCoordinator(
            LessonRepository lessonRepository,
            ContentSyncQueueRepository syncQueueRepository,
            CourseServiceClient courseServiceClient,
            EnrollmentServiceClient enrollmentServiceClient
    ) {
        this.lessonRepository = lessonRepository;
        this.syncQueueRepository = syncQueueRepository;
        this.courseServiceClient = courseServiceClient;
        this.enrollmentServiceClient = enrollmentServiceClient;
    }

    @Transactional
    public void syncAll(String courseId, String thumbnailUrl) {
        pushCourseReadiness(courseId, thumbnailUrl);
        pushEnrollmentLessons(courseId);
    }

    @Transactional
    public void pushCourseReadiness(String courseId, String thumbnailUrl) {
        int publishedCount = (int) lessonRepository.countByCourseIdAndPublishedTrue(courseId);
        int requiredCount = (int) lessonRepository.countByCourseIdAndPublishedTrueAndRequiredForCompletionTrue(courseId);
        boolean ready = publishedCount > 0;
        try {
            courseServiceClient.updateContentReadiness(
                    courseId,
                    new CourseServiceClient.ContentReadinessPayload(publishedCount, requiredCount, ready, thumbnailUrl));
            syncQueueRepository.deleteById(new ContentSyncQueue.SyncKey(courseId, SYNC_COURSE_READINESS));
        } catch (RuntimeException ex) {
            enqueue(courseId, SYNC_COURSE_READINESS, ex.getMessage());
        }
    }

    @Transactional
    public void pushEnrollmentLessons(String courseId) {
        List<Lesson> lessons = lessonRepository.findByCourseIdOrderBySectionIdAscPositionAsc(courseId);
        List<EnrollmentServiceClient.LessonEntry> entries = lessons.stream()
                .map(l -> new EnrollmentServiceClient.LessonEntry(
                        l.getId(), l.isRequiredForCompletion(), l.isPublished()))
                .toList();
        try {
            enrollmentServiceClient.syncCourseLessons(courseId, new EnrollmentServiceClient.SyncLessonsPayload(entries));
            syncQueueRepository.deleteById(new ContentSyncQueue.SyncKey(courseId, SYNC_ENROLLMENT_LESSONS));
        } catch (RuntimeException ex) {
            enqueue(courseId, SYNC_ENROLLMENT_LESSONS, ex.getMessage());
        }
    }

    @Scheduled(fixedDelay = 60000L, initialDelay = 30000L)
    @Transactional
    public void retryPending() {
        List<ContentSyncQueue> pending = syncQueueRepository.findAll();
        if (pending.isEmpty()) return;
        for (ContentSyncQueue item : pending) {
            if (SYNC_COURSE_READINESS.equals(item.getSyncType())) {
                pushCourseReadiness(item.getCourseId(), null);
            } else if (SYNC_ENROLLMENT_LESSONS.equals(item.getSyncType())) {
                pushEnrollmentLessons(item.getCourseId());
            }
        }
    }

    private void enqueue(String courseId, String syncType, String error) {
        String trimmed = error != null && error.length() > 490 ? error.substring(0, 490) : error;
        ContentSyncQueue.SyncKey key = new ContentSyncQueue.SyncKey(courseId, syncType);
        ContentSyncQueue q = syncQueueRepository.findById(key).orElseGet(() -> {
            ContentSyncQueue fresh = new ContentSyncQueue();
            fresh.setCourseId(courseId);
            fresh.setSyncType(syncType);
            fresh.setAttempts(0);
            return fresh;
        });
        q.setAttempts(q.getAttempts() + 1);
        q.setLastError(trimmed);
        q.setUpdatedAt(Instant.now());
        syncQueueRepository.save(q);
        log.warn("Deferred {} sync for courseId={}: {}", syncType, courseId, trimmed);
    }
}
