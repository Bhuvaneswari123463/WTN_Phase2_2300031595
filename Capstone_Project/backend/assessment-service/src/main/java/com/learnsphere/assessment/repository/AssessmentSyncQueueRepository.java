package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.AssessmentSyncQueue;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentSyncQueueRepository extends JpaRepository<AssessmentSyncQueue, String> {
    Optional<AssessmentSyncQueue> findByDedupKey(String dedupKey);
    List<AssessmentSyncQueue> findTop50ByOrderByUpdatedAtAsc();
}
