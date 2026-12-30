package com.learnsphere.certificate.service;

import com.learnsphere.certificate.entity.Certificate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class CertificateNotificationService {

    private static final Logger log = LoggerFactory.getLogger(CertificateNotificationService.class);

    private final JavaMailSender mailSender;
    private final String mailFrom;
    private final String frontendBaseUrl;

    public CertificateNotificationService(
            JavaMailSender mailSender,
            @Value("${learnsphere.certificates.mail-from:no-reply@learnsphere.local}") String mailFrom,
            @Value("${learnsphere.certificates.frontend-base-url:http://localhost:5173}") String frontendBaseUrl) {
        this.mailSender = mailSender;
        this.mailFrom = mailFrom;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    public boolean sendIssuedEmail(Certificate cert) {
        if (cert.isNotificationSent() || !StringUtils.hasText(cert.getStudentEmail())) {
            return cert.isNotificationSent();
        }
        try {
            String certUrl = frontendBaseUrl + "/student/certificates";
            String verifyUrl = frontendBaseUrl + "/verify/" + cert.getVerificationCode();

            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(mailFrom);
            msg.setTo(cert.getStudentEmail());
            msg.setSubject("Your LearnSphere Certificate for " + cert.getCourseTitle());
            msg.setText("Congratulations " + cert.getStudentName() + "!\n\n"
                    + "You have successfully completed all required lessons, assignments, and quizzes for:\n"
                    + "  Course: " + cert.getCourseTitle() + "\n"
                    + "  Instructor: " + cert.getInstructorName() + "\n"
                    + "  Certificate No: " + cert.getCertificateNumber() + "\n"
                    + "  Completion Date: " + cert.getCompletionDate() + "\n\n"
                    + "View & Download your PDF Certificate: " + certUrl + "\n"
                    + "Public Verification Link: " + verifyUrl + "\n\n"
                    + "Keep learning,\nLearnSphere LMS Team");
            mailSender.send(msg);
            return true;
        } catch (Exception ex) {
            // Notification failures must NEVER invalidate a successfully issued certificate.
            log.warn("Certificate email failed for cert={} recipient={}: {}",
                    cert.getCertificateNumber(), cert.getStudentEmail(), ex.getMessage());
            return false;
        }
    }
}
