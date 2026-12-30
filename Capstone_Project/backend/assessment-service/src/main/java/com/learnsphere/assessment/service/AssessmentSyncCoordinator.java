package com.learnsphere.assessment.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnsphere.assessment.client.EnrollmentServiceClient;
import com.learnsphere.assessment.client.EnrollmentServiceClient.AssessmentEntry;
import com.learnsphere.assessment.client.EnrollmentServiceClient.StudentAssessmentStatusPayload;
import com.learnsphere.assessment.client.EnrollmentServiceClient.SyncAssessmentsPayload;
import com.learnsphere.assessment.entity.AssessmentEnums.AssessmentStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.SyncType;
import com.learnsphere.assessment.entity.AssessmentSyncQueue;
import com.learnsphere.assessment.entity.Assignment;
import com.learnsphere.assessment.entity.Quiz;
import com.learnsphere.assessment.repository.AssessmentSyncQueueRepository;
import com.learnsphere.assessment.repository.AssignmentRepository;
import com.learnsphere.assessment.repository.QuizRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssessmentSyncCoordinator {

    private static final Logger log = LoggerFactory.getLogger(AssessmentSyncCoordinator.class);

    private final AssignmentRepository assignmentRepository;
    private final QuizRepository quizRepository;
    private final EnrollmentServiceClient enrollmentClient;
    private final AssessmentSyncQueueRepository syncQueueRepository;
    private final ObjectMapper objectMapper;

    public AssessmentSyncCoordinator(
            AssignmentRepository assignmentRepository,
            QuizRepository quizRepository,
            EnrollmentServiceClient enrollmentClient,
            AssessmentSyncQueueRepository syncQueueRepository,
            ObjectMapper objectMapper) {
        this.assignmentRepository = assignmentRepository;
        this.quizRepository = quizRepository;
        this.enrollmentClient = enrollmentClient;
        this.syncQueueRepository = syncQueueRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void syncCourseRequirements(String courseId) {
        List<AssessmentEntry> entries = new ArrayList<>();
        int maxVersion = 1;
        for (Assignment a : assignmentRepository.findByCourseIdOrderByCreatedAtAsc(courseId)) {
            if (a.getStatus() == AssessmentStatus.PUBLISHED) {
                entries.add(new AssessmentEntry(
                        a.getId(), "ASSIGNMENT", a.getTitle(), a.isRequiredForCompletion(), true, a.getVersionNumber()));
                maxVersion = Math.max(maxVersion, a.getVersionNumber());
            }
        }
        for (Quiz q : quizRepository.findByCourseIdOrderByCreatedAtAsc(courseId)) {
            if (q.getStatus() == AssessmentStatus.PUBLISHED) {
                entries.add(new AssessmentEntry(
                        q.getId(), "QUIZ", q.getTitle(), q.isRequiredForCompletion(), true, Math.max(1, q.getCurrentVersionNumber())));
                maxVersion = Math.max(maxVersion, Math.max(1, q.getCurrentVersionNumber()));
            }
        }
        SyncAssessmentsPayload payload = new SyncAssessmentsPayload(entries, maxVersion);
        String dedupKey = "REQ:" + courseId;
        try {
            enrollmentClient.syncCourseAssessments(courseId, payload);
            syncQueueRepository.findByDedupKey(dedupKey).ifPresent(syncQueueRepository::delete);
        } catch (RuntimeException ex) {
            log.warn("Outbox queueing course assessments sync for course={}: {}", courseId, ex.getMessage());
            enqueue(SyncType.COURSE_REQUIREMENTS, dedupKey, courseId, null, payload, ex.getMessage());
        }
    }

    @Transactional
    public void syncStudentStatus(
            String courseId,
            String studentId,
            String assessmentId,
            String assessmentType,
            String status,
            boolean passed,
            BigDecimal scorePercentage,
            int attemptCount,
            Instant passedAt) {
        long sourceVersion = Instant.now().toEpochMilli();
        StudentAssessmentStatusPayload payload = new StudentAssessmentStatusPayload(
                assessmentId,
                assessmentType,
                status,
                passed,
                scorePercentage,
                attemptCount,
                sourceVersion,
                passedAt != null ? passedAt.toString() : null);
        String dedupKey = "STU:" + courseId + ":" + studentId + ":" + assessmentId;
        try {
            enrollmentClient.syncStudentAssessmentStatus(courseId, studentId, payload);
            syncQueueRepository.findByDedupKey(dedupKey).ifPresent(syncQueueRepository::delete);
        } catch (RuntimeException ex) {
            log.warn("Outbox queueing student assessment status course={} student={} assessment={}: {}",
                    courseId, studentId, assessmentId, ex.getMessage());
            enqueue(SyncType.STUDENT_STATUS, dedupKey, courseId, studentId, payload, ex.getMessage());
        }
    }

    @Scheduled(fixedDelayString = "${learnsphere.sync.poll-ms:15000}")
    @Transactional
    public void retryPendingSyncs() {
        List<AssessmentSyncQueue> items = syncQueueRepository.findTop50ByOrderByUpdatedAtAsc();
        for (AssessmentSyncQueue item : items) {
            try {
                if (item.getSyncType() == SyncType.COURSE_REQUIREMENTS) {
                    SyncAssessmentsPayload p = objectMapper.readValue(item.getPayloadJson(), SyncAssessmentsPayload.class);
                    enrollmentClient.syncCourseAssessments(item.getCourseId(), p);
                } else {
                    StudentAssessmentStatusPayload p = objectMapper.readValue(item.getPayloadJson(), StudentAssessmentStatusPayload.class);
                    enrollmentClient.syncStudentAssessmentStatus(item.getCourseId(), item.getStudentId(), p);
                }
                syncQueueRepository.delete(item);
            } catch (Exception ex) {
                item.setAttempts(item.getAttempts() + 1);
                item.setLastError(truncate(ex.getMessage()));
                item.setUpdatedAt(Instant.now());
                syncQueueRepository.save(item);
            }
        }
    }

    private void enqueue(SyncType type, String dedupKey, String courseId, String studentId, Object payload, String err) {
        try {
            Instant now = Instant.now();
            AssessmentSyncQueue q = syncQueueRepository.findByDedupKey(dedupKey).orElseGet(() -> {
                AssessmentSyncQueue fresh = new AssessmentSyncQueue();
                fresh.setId(UUID.randomUUID().toString());
                fresh.setSyncType(type);
                fresh.setDedupKey(dedupKey);
                fresh.setCourseId(courseId);
                fresh.setStudentId(studentId);
                fresh.setCreatedAt(now);
                return fresh;
            });
            q.setPayloadJson(objectMapper.writeValueAsString(payload));
            q.setAttempts(q.getAttempts() + 1);
            q.setLastError(truncate(err));
            q.setUpdatedAt(now);
            syncQueueRepository.save(q);
        } catch (Exception ser) {
            log.error("Failed to serialize assessment sync outbox payload key={}", dedupKey, ser);
        }
    }

    private String truncate(String s) {
        if (s == null) return "Unknown error";
        return s.length() <= 480 ? s : s.substring(0, 480);
    }
}
