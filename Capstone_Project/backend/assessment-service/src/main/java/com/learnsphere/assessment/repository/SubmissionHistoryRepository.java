package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.SubmissionHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionHistoryRepository extends JpaRepository<SubmissionHistory, String> {
    List<SubmissionHistory> findBySubmissionIdOrderByCreatedAtDesc(String submissionId);
}
