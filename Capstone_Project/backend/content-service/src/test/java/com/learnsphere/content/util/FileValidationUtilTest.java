package com.learnsphere.content.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.learnsphere.content.exception.ContentException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class FileValidationUtilTest {

    @Test
    void acceptsValidMp4WebmPdfAndTxt() {
        byte[] mp4 = new byte[]{0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm', 0, 0, 0, 0};
        assertThat(FileValidationUtil.validateMaterial(mp4, mp4.length, "intro.mp4", 10_000, 10_000).detectedMime())
                .isEqualTo("video/mp4");

        byte[] webm = new byte[]{0x1A, 0x45, (byte) 0xDF, (byte) 0xA3, 0, 0, 0, 0, 0, 0, 0, 0};
        assertThat(FileValidationUtil.validateMaterial(webm, webm.length, "demo.webm", 10_000, 10_000).detectedMime())
                .isEqualTo("video/webm");

        byte[] pdf = "%PDF-1.7\nhello".getBytes(StandardCharsets.US_ASCII);
        assertThat(FileValidationUtil.validateMaterial(pdf, pdf.length, "notes.pdf", 10_000, 10_000).detectedMime())
                .isEqualTo("application/pdf");

        byte[] txt = "Hello LearnSphere Java notes".getBytes(StandardCharsets.UTF_8);
        assertThat(FileValidationUtil.validateMaterial(txt, txt.length, "readme.txt", 10_000, 10_000).detectedMime())
                .isEqualTo("text/plain;charset=UTF-8");
    }

    @Test
    void rejectsExecutablesSpoofedExtensionsAndOversizedFiles() {
        byte[] mz = new byte[]{'M', 'Z', 0x50, 0x00, 0, 0, 0, 0, 0, 0, 0, 0};
        assertThatThrownBy(() -> FileValidationUtil.validateMaterial(mz, mz.length, "video.mp4", 10_000, 10_000))
                .isInstanceOf(ContentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.UNSUPPORTED_MEDIA_TYPE);

        byte[] fakeMp4 = "not really a video at all".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> FileValidationUtil.validateMaterial(fakeMp4, fakeMp4.length, "fake.mp4", 10_000, 10_000))
                .isInstanceOf(ContentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.UNSUPPORTED_MEDIA_TYPE);

        byte[] html = "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> FileValidationUtil.validateMaterial(html, html.length, "bad.html", 10_000, 10_000))
                .isInstanceOf(ContentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.UNSUPPORTED_MEDIA_TYPE);

        byte[] pdf = "%PDF-1.7\nhello".getBytes(StandardCharsets.US_ASCII);
        assertThatThrownBy(() -> FileValidationUtil.validateMaterial(pdf, 50_000_000L, "big.pdf", 200_000_000L, 25_000_000L))
                .isInstanceOf(ContentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.PAYLOAD_TOO_LARGE);
    }

    @Test
    void sanitizesPathTraversalFilenames() {
        String safe = FileValidationUtil.sanitizeFilename("../../etc/passwd;rm.pdf", "pdf");
        assertThat(safe).doesNotContain("..").doesNotContain("/").doesNotContain(";");
    }
}
