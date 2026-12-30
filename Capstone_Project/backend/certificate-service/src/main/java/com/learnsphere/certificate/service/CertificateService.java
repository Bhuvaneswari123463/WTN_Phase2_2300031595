package com.learnsphere.certificate.service;

import com.learnsphere.certificate.dto.CertificateDtos.AdminCertificateStatsResponse;
import com.learnsphere.certificate.dto.CertificateDtos.CertificateEligibilityResponse;
import com.learnsphere.certificate.dto.CertificateDtos.CertificateResponse;
import com.learnsphere.certificate.dto.CertificateDtos.PageResponse;
import com.learnsphere.certificate.dto.CertificateDtos.PublicVerificationResponse;
import com.learnsphere.certificate.dto.CertificateDtos.RevokeCertificateRequest;
import com.learnsphere.certificate.entity.Certificate;
import com.learnsphere.certificate.entity.Certificate.Status;

public interface CertificateService {

    record IssueResult(CertificateResponse certificate, boolean created) {}

    CertificateEligibilityResponse checkEligibility(String studentId, String courseId, boolean autoIssue);
    IssueResult issueCertificate(String actorId, String actorRole, String studentId, String courseId);
    PageResponse<CertificateResponse> listMyCertificates(String studentId, int page, int size);
    CertificateResponse getCertificate(String certificateId, String actorId, String actorRole);
    Certificate authorizePdfDownload(String certificateId, String actorId, String actorRole);
    PageResponse<CertificateResponse> listCourseCertificates(String courseId, String actorId, String actorRole, int page, int size);
    PublicVerificationResponse verifyPublic(String identifier);
    PageResponse<CertificateResponse> listAdminCertificates(Status status, String q, int page, int size);
    AdminCertificateStatsResponse getAdminStats();
    CertificateResponse revokeCertificate(String certificateId, String actorId, String actorRole, RevokeCertificateRequest request);
}
