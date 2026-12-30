package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.SubmissionAttachment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionAttachmentRepository extends JpaRepository<SubmissionAttachment, String> {
    List<SubmissionAttachment> findBySubmissionIdOrderByCreatedAtAsc(String submissionId);
    Optional<SubmissionAttachment> findByFileId(String fileId);
}
