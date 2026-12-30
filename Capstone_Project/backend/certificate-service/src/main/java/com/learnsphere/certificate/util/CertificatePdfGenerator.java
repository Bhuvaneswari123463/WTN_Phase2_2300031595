package com.learnsphere.certificate.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Component;

@Component
public class CertificatePdfGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMMM d, yyyy");

    public record CertificateRenderData(
            String certificateNumber,
            String verificationCode,
            String studentName,
            String courseTitle,
            String instructorName,
            LocalDate completionDate,
            String verificationUrl
    ) {}

    public byte[] generatePdf(CertificateRenderData data) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            // A4 Landscape (841.89 x 595.28 pt)
            PDRectangle pageSize = new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
            PDPage page = new PDPage(pageSize);
            doc.addPage(page);

            float w = pageSize.getWidth();
            float h = pageSize.getHeight();

            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font fontItalic = new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                // Soft ivory/white background
                cs.setNonStrokingColor(0.99f, 0.99f, 1.0f);
                cs.addRect(0, 0, w, h);
                cs.fill();

                // Top royal indigo accent band
                cs.setNonStrokingColor(0.11f, 0.16f, 0.34f);
                cs.addRect(0, h - 18, w, 18);
                cs.fill();

                // Bottom indigo accent band
                cs.addRect(0, 0, w, 14);
                cs.fill();

                // Outer slate border
                cs.setStrokingColor(0.11f, 0.16f, 0.34f);
                cs.setLineWidth(2.4f);
                cs.addRect(26, 28, w - 52, h - 58);
                cs.stroke();

                // Inner gold accent border
                cs.setStrokingColor(0.76f, 0.60f, 0.24f);
                cs.setLineWidth(1.1f);
                cs.addRect(34, 36, w - 68, h - 74);
                cs.stroke();

                // Brand Header
                drawCentered(cs, fontBold, 14, "LEARNSPHERE  LMS", w, h - 78, 0.11f, 0.16f, 0.34f);
                cs.setStrokingColor(0.76f, 0.60f, 0.24f);
                cs.setLineWidth(1.0f);
                cs.moveTo(w / 2 - 90, h - 88);
                cs.lineTo(w / 2 + 90, h - 88);
                cs.stroke();

                // Heading
                drawCentered(cs, fontBold, 34, "CERTIFICATE OF COMPLETION", w, h - 140, 0.08f, 0.12f, 0.24f);
                drawCentered(cs, fontItalic, 14, "This certifies that", w, h - 182, 0.36f, 0.41f, 0.50f);

                // Student Name
                String student = safeText(data.studentName());
                float nameSize = student.length() > 30 ? 28 : 34;
                drawCentered(cs, fontBold, nameSize, student, w, h - 230, 0.18f, 0.27f, 0.66f);

                // Underline under student name
                cs.setStrokingColor(0.76f, 0.60f, 0.24f);
                cs.setLineWidth(1.0f);
                cs.moveTo(w / 2 - 190, h - 242);
                cs.lineTo(w / 2 + 190, h - 242);
                cs.stroke();

                drawCentered(cs, fontRegular, 14, "has successfully completed all required lessons, assignments, and quizzes for", w, h - 275, 0.30f, 0.35f, 0.43f);

                // Course Title
                String course = safeText(data.courseTitle());
                float courseSize = course.length() > 48 ? 19 : 24;
                drawCentered(cs, fontBold, courseSize, course, w, h - 318, 0.08f, 0.12f, 0.24f);

                // Completion Date
                String dateText = "Completed on " + data.completionDate().format(DATE_FMT);
                drawCentered(cs, fontRegular, 13, dateText, w, h - 356, 0.30f, 0.35f, 0.43f);

                // Left Signature Column (Instructor — NO fake handwritten signature!)
                float leftCenter = 185;
                cs.setStrokingColor(0.45f, 0.50f, 0.58f);
                cs.setLineWidth(0.9f);
                cs.moveTo(leftCenter - 95, 132);
                cs.lineTo(leftCenter + 95, 132);
                cs.stroke();
                drawCenteredAt(cs, fontBold, 12, safeText(data.instructorName()), leftCenter, 114, 0.08f, 0.12f, 0.24f);
                drawCenteredAt(cs, fontRegular, 10, "Course Instructor", leftCenter, 99, 0.40f, 0.45f, 0.53f);

                // Center Authorized Line (Clean typography, no fake cursive)
                float midCenter = w / 2;
                cs.moveTo(midCenter - 95, 132);
                cs.lineTo(midCenter + 95, 132);
                cs.stroke();
                drawCenteredAt(cs, fontBold, 12, "LearnSphere LMS", midCenter, 114, 0.08f, 0.12f, 0.24f);
                drawCenteredAt(cs, fontRegular, 10, "Authorized Platform Credential", midCenter, 99, 0.40f, 0.45f, 0.53f);

                // Scannable QR Code (Right)
                BufferedImage qrImg = createQrImage(data.verificationUrl(), 180);
                PDImageXObject pdQr = LosslessFactory.createFromImage(doc, qrImg);
                float qrSize = 88;
                float qrX = w - 160;
                float qrY = 88;
                cs.drawImage(pdQr, qrX, qrY, qrSize, qrSize);
                drawCenteredAt(cs, fontRegular, 8, "Scan to verify", qrX + qrSize / 2, 76, 0.35f, 0.40f, 0.48f);

                // Footer Metadata
                cs.beginText();
                cs.setFont(fontBold, 9);
                cs.setNonStrokingColor(0.25f, 0.30f, 0.38f);
                cs.newLineAtOffset(56, 56);
                cs.showText("Certificate No: " + safeText(data.certificateNumber())
                        + "    |    Verification Code: " + safeText(data.verificationCode()));
                cs.endText();

                cs.beginText();
                cs.setFont(fontRegular, 8.5f);
                cs.setNonStrokingColor(0.40f, 0.45f, 0.53f);
                cs.newLineAtOffset(56, 44);
                cs.showText("Verify at: " + safeText(data.verificationUrl()));
                cs.endText();
            }

            doc.save(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate certificate PDF", ex);
        }
    }

    public BufferedImage createQrImage(String text, int size) throws Exception {
        BitMatrix matrix = new MultiFormatWriter().encode(
                text, BarcodeFormat.QR_CODE, size, size,
                Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 1));
        return MatrixToImageWriter.toBufferedImage(matrix);
    }

    private void drawCentered(PDPageContentStream cs, PDType1Font font, float size, String text,
                              float pageWidth, float y, float r, float g, float b) throws IOException {
        drawCenteredAt(cs, font, size, text, pageWidth / 2, y, r, g, b);
    }

    private void drawCenteredAt(PDPageContentStream cs, PDType1Font font, float size, String text,
                                float centerX, float y, float r, float g, float b) throws IOException {
        float textWidth = font.getStringWidth(text) / 1000f * size;
        cs.beginText();
        cs.setFont(font, size);
        cs.setNonStrokingColor(r, g, b);
        cs.newLineAtOffset(centerX - textWidth / 2f, y);
        cs.showText(text);
        cs.endText();
    }

    /** Strip characters not representable in Standard 14 WinAnsi encoding so PDFBox never throws. */
    private String safeText(String input) {
        if (input == null || input.isBlank()) return "-";
        StringBuilder sb = new StringBuilder(input.length());
        for (char c : input.toCharArray()) {
            sb.append((c >= 32 && c <= 126) || (c >= 160 && c <= 255) ? c : ' ');
        }
        return sb.toString().trim();
    }
}
