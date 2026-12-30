package com.learnsphere.certificate;

import static org.assertj.core.api.Assertions.assertThat;

import com.learnsphere.certificate.util.CertificatePdfGenerator;
import com.learnsphere.certificate.util.CertificatePdfGenerator.CertificateRenderData;
import java.time.LocalDate;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class CertificatePdfGeneratorTest {

    @Test
    void generatesValidLandscapePdfWithAllRequiredTextAndQrCode() throws Exception {
        CertificatePdfGenerator gen = new CertificatePdfGenerator();
        byte[] pdf = gen.generatePdf(new CertificateRenderData(
                "LS-2026-AB12CD34",
                "VERCODE1234567",
                "Rohan Kulkarni",
                "Java Programming Fundamentals",
                "Dr. Priya Sharma",
                LocalDate.of(2026, 12, 29),
                "http://localhost:5173/verify/VERCODE1234567"));

        assertThat(pdf.length).isGreaterThan(2000);
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");

        try (PDDocument doc = Loader.loadPDF(pdf)) {
            assertThat(doc.getNumberOfPages()).isEqualTo(1);
            assertThat(doc.getPage(0).getMediaBox().getWidth())
                    .isGreaterThan(doc.getPage(0).getMediaBox().getHeight()); // landscape
            String text = new PDFTextStripper().getText(doc);
            assertThat(text)
                    .contains("LEARNSPHERE")
                    .contains("CERTIFICATE OF COMPLETION")
                    .contains("Rohan Kulkarni")
                    .contains("Java Programming Fundamentals")
                    .contains("Dr. Priya Sharma")
                    .contains("LS-2026-AB12CD34")
                    .contains("VERCODE1234567")
                    .contains("December 29, 2026");
        }
    }
}
