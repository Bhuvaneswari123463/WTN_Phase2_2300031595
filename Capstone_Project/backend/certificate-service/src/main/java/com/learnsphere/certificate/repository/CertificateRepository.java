package com.learnsphere.certificate.repository;

import com.learnsphere.certificate.entity.Certificate;
import com.learnsphere.certificate.entity.Certificate.Status;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CertificateRepository extends JpaRepository<Certificate, String> {

    Optional<Certificate> findByStudentIdAndCourseId(String studentId, String courseId);
    Optional<Certificate> findByVerificationCodeIgnoreCase(String code);
    Optional<Certificate> findByCertificateNumberIgnoreCase(String number);
    Page<Certificate> findByStudentIdOrderByIssuedAtDesc(String studentId, Pageable pageable);
    Page<Certificate> findByCourseIdOrderByIssuedAtDesc(String courseId, Pageable pageable);
    long countByStatus(Status status);

    @Query("""
        SELECT c FROM Certificate c
        WHERE (:status IS NULL OR c.status = :status)
          AND (:q IS NULL OR LOWER(c.studentName) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(c.courseTitle) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(c.certificateNumber) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(c.verificationCode) LIKE LOWER(CONCAT('%', :q, '%')))
    """)
    Page<Certificate> searchAdmin(@Param("status") Status status, @Param("q") String q, Pageable pageable);
}
