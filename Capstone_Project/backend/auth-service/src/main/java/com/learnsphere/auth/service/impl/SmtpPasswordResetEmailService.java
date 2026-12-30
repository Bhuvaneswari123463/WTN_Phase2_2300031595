package com.learnsphere.auth.service.impl;

import com.learnsphere.auth.config.AuthProperties;
import com.learnsphere.auth.service.PasswordResetEmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class SmtpPasswordResetEmailService implements PasswordResetEmailService {

    private static final Logger log = LoggerFactory.getLogger(SmtpPasswordResetEmailService.class);

    private final JavaMailSender mailSender;
    private final AuthProperties props;

    public SmtpPasswordResetEmailService(JavaMailSender mailSender, AuthProperties props) {
        this.mailSender = mailSender;
        this.props = props;
    }

    @Override
    public void sendPasswordResetEmail(String recipientEmail, String fullName, String rawResetToken) {
        String encodedToken = URLEncoder.encode(rawResetToken, StandardCharsets.UTF_8);
        String baseUrl = props.getFrontendBaseUrl().replaceAll("/+$", "");
        String resetUrl = baseUrl + "/reset-password?token=" + encodedToken;
        long minutes = Math.max(1L, props.getPasswordResetExpirationSeconds() / 60L);

        String plainText = """
                Hello %s,

                We received a request to reset your LearnSphere LMS password.
                Use the link below within %d minutes to choose a new password:

                %s

                If you did not request this, you can safely ignore this email.
                """.formatted(fullName, minutes, resetUrl);

        String html = """
                <div style="font-family:Arial,sans-serif;max-width:560px;margin:0 auto;color:#0f172a;">
                  <h2 style="color:#4338ca;">Reset your LearnSphere password</h2>
                  <p>Hello %s,</p>
                  <p>We received a request to reset your password. Click the button below within <strong>%d minutes</strong> to set a new password:</p>
                  <p style="margin:24px 0;">
                    <a href="%s" style="background:#4338ca;color:#ffffff;padding:12px 20px;border-radius:8px;text-decoration:none;font-weight:600;">Reset Password</a>
                  </p>
                  <p style="font-size:12px;color:#64748b;">If you did not request this reset, you can safely ignore this email.</p>
                </div>
                """.formatted(escapeHtml(fullName), minutes, escapeHtml(resetUrl));

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(props.getMailFrom());
            helper.setTo(recipientEmail);
            helper.setSubject("LearnSphere — Password Reset Request");
            helper.setText(plainText, html);
            mailSender.send(message);
            // Never log the raw reset token or URL
            log.info("Password reset email dispatched to recipient={}", maskEmail(recipientEmail));
        } catch (MessagingException | RuntimeException ex) {
            log.error("Failed to dispatch password reset email to recipient={}: {}",
                    maskEmail(recipientEmail), ex.getMessage());
        }
    }

    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
