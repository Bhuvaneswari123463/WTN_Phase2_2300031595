package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.AssignmentAttachment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentAttachmentRepository extends JpaRepository<AssignmentAttachment, String> {
    List<AssignmentAttachment> findByAssignmentIdOrderByCreatedAtAsc(String assignmentId);
    Optional<AssignmentAttachment> findByFileId(String fileId);
}
