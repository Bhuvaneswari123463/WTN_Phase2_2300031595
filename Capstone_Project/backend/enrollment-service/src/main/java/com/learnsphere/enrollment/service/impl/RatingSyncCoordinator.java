package com.learnsphere.enrollment.service.impl;

import com.learnsphere.enrollment.client.CourseServiceClient;
import com.learnsphere.enrollment.entity.RatingSyncQueue;
import com.learnsphere.enrollment.repository.RatingSyncQueueRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * One-way aggregate rating synchronizer to CourseService with persistent retry queue.
 * Failures never roll back student review submissions; pending updates reconcile automatically.
 */
@Component
public class RatingSyncCoordinator {

    private static final Logger log = LoggerFactory.getLogger(RatingSyncCoordinator.class);

    private final CourseServiceClient courseServiceClient;
    private final RatingSyncQueueRepository queueRepository;

    public RatingSyncCoordinator(
            CourseServiceClient courseServiceClient,
            RatingSyncQueueRepository queueRepository
    ) {
        this.courseServiceClient = courseServiceClient;
        this.queueRepository = queueRepository;
    }

    @Transactional
    public boolean syncOrEnqueue(String courseId, BigDecimal averageRating, int ratingCount) {
        try {
            courseServiceClient.updateRatingSummary(
                    courseId, new CourseServiceClient.RatingSummaryPayload(averageRating, ratingCount));
            queueRepository.deleteById(courseId);
            return true;
        } catch (RuntimeException ex) {
            String err = ex.getMessage();
            if (err != null && err.length() > 490) {
                err = err.substring(0, 490);
            }
            RatingSyncQueue item = queueRepository.findById(courseId).orElseGet(() -> {
                RatingSyncQueue q = new RatingSyncQueue();
                q.setCourseId(courseId);
                q.setAttempts(0);
                return q;
            });
            item.setAverageRating(averageRating);
            item.setRatingCount(ratingCount);
            item.setAttempts(item.getAttempts() + 1);
            item.setLastError(err);
            item.setUpdatedAt(Instant.now());
            queueRepository.save(item);
            log.warn("Deferred rating sync for courseId={} (avg={}, count={}): {}",
                    courseId, averageRating, ratingCount, err);
            return false;
        }
    }

    @Scheduled(fixedDelay = 60000L, initialDelay = 30000L)
    @Transactional
    public void retryPendingSyncs() {
        List<RatingSyncQueue> pending = queueRepository.findAll();
        if (pending.isEmpty()) {
            return;
        }
        int recovered = 0;
        for (RatingSyncQueue item : pending) {
            try {
                courseServiceClient.updateRatingSummary(
                        item.getCourseId(),
                        new CourseServiceClient.RatingSummaryPayload(item.getAverageRating(), item.getRatingCount()));
                queueRepository.delete(item);
                recovered++;
            } catch (RuntimeException ex) {
                item.setAttempts(item.getAttempts() + 1);
                String msg = ex.getMessage();
                item.setLastError(msg != null && msg.length() > 490 ? msg.substring(0, 490) : msg);
                item.setUpdatedAt(Instant.now());
                queueRepository.save(item);
            }
        }
        if (recovered > 0) {
            log.info("Recovered {} deferred course rating sync(s)", recovered);
        }
    }
}
