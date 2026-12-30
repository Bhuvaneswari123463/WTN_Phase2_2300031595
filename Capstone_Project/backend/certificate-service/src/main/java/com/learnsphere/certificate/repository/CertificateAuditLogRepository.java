package com.learnsphere.certificate.repository;

import com.learnsphere.certificate.entity.CertificateAuditLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificateAuditLogRepository extends JpaRepository<CertificateAuditLog, String> {
    List<CertificateAuditLog> findByCertificateIdOrderByCreatedAtDesc(String certificateId);
}
