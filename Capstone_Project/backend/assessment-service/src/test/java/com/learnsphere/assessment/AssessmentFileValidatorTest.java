package com.learnsphere.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.learnsphere.assessment.exception.AssessmentException;
import com.learnsphere.assessment.util.AssessmentFileValidator;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class AssessmentFileValidatorTest {

    @Test
    void acceptsValidJavaAndPdfFiles() {
        MockMultipartFile javaFile = new MockMultipartFile(
                "file", "Calculator.java", "text/x-java-source",
                "public class Calculator { public static int add(int a, int b) { return a + b; } }".getBytes(StandardCharsets.UTF_8));
        var validated = AssessmentFileValidator.validate(javaFile, Set.of("JAVA", "PDF"), 5_000_000, 50, 10_000_000);
        assertThat(validated.contentType()).isEqualTo("text/x-java-source");
        assertThat(validated.sha256()).hasSize(64);

        MockMultipartFile pdfFile = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "%PDF-1.7\n1 0 obj\n".getBytes(StandardCharsets.ISO_8859_1));
        assertThat(AssessmentFileValidator.validate(pdfFile, Set.of("PDF"), 5_000_000, 50, 10_000_000).extension())
                .isEqualTo("pdf");
    }

    @Test
    void rejectsSpoofedExecutableAndZipPathTraversal() throws Exception {
        MockMultipartFile fakePdf = new MockMultipartFile(
                "file", "malware.pdf", "application/pdf", new byte[]{'M', 'Z', 0x01, 0x02, 0x03, 0x04});
        assertThatThrownBy(() -> AssessmentFileValidator.validate(fakePdf, Set.of("PDF"), 5_000_000, 50, 10_000_000))
                .isInstanceOf(AssessmentException.class)
                .hasMessageContaining("Executable");

        MockMultipartFile exe = new MockMultipartFile("file", "run.exe", "application/octet-stream", new byte[]{1, 2, 3});
        assertThatThrownBy(() -> AssessmentFileValidator.validate(exe, Set.of("ZIP", "PDF"), 5_000_000, 50, 10_000_000))
                .isInstanceOf(AssessmentException.class);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("../evil.txt"));
            zos.write("bad".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        MockMultipartFile badZip = new MockMultipartFile("file", "proj.zip", "application/zip", baos.toByteArray());
        assertThatThrownBy(() -> AssessmentFileValidator.validate(badZip, Set.of("ZIP"), 5_000_000, 50, 10_000_000))
                .isInstanceOf(AssessmentException.class)
                .hasMessageContaining("traversal");
    }

    @Test
    void rejectsDisallowedFormatAndZipContainingExecutable() throws Exception {
        MockMultipartFile javaFile = new MockMultipartFile("file", "Main.java", "text/plain", "class Main {}".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> AssessmentFileValidator.validate(javaFile, Set.of("PDF"), 5_000_000, 50, 10_000_000))
                .isInstanceOf(AssessmentException.class);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("script.bat"));
            zos.write("echo hi".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        MockMultipartFile exeZip = new MockMultipartFile("file", "src.zip", "application/zip", baos.toByteArray());
        assertThatThrownBy(() -> AssessmentFileValidator.validate(exeZip, Set.of("ZIP"), 5_000_000, 50, 10_000_000))
                .isInstanceOf(AssessmentException.class);
    }
}
