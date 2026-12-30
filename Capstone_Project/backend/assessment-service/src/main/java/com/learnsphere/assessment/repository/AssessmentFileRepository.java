package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.AssessmentFile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentFileRepository extends JpaRepository<AssessmentFile, String> {}
