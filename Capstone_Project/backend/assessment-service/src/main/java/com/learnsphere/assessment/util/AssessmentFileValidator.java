package com.learnsphere.assessment.util;

import com.learnsphere.assessment.exception.AssessmentException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

public final class AssessmentFileValidator {

    private static final Map<String, String> EXT_TO_CONTENT_TYPE = Map.of(
            "pdf", "application/pdf",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "txt", "text/plain",
            "java", "text/x-java-source",
            "zip", "application/zip",
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg"
    );

    private static final Set<String> DANGEROUS_EXT = Set.of(
            "exe", "dll", "bat", "cmd", "sh", "ps1", "msi", "js", "vbs", "jar", "class", "php", "py", "html", "htm", "svg"
    );

    private AssessmentFileValidator() {
    }

    public record ValidatedFile(
            String sanitizedFilename,
            String extension,
            String contentType,
            long sizeBytes,
            String sha256,
            byte[] bytes
    ) {}

    public static ValidatedFile validate(
            MultipartFile file,
            Set<String> allowedFormatsUpper,
            long maxBytes,
            int maxZipEntries,
            long maxZipUncompressedBytes) {
        if (file == null || file.isEmpty()) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Uploaded file must not be empty");
        }
        if (file.getSize() > maxBytes) {
            throw new AssessmentException(HttpStatus.PAYLOAD_TOO_LARGE, "PAYLOAD_TOO_LARGE",
                    "File exceeds maximum allowed size of " + (maxBytes / (1024 * 1024)) + " MB");
        }

        String rawName = file.getOriginalFilename();
        String safeName = sanitizeFilename(rawName);
        String ext = extractExtension(safeName);
        if (!StringUtils.hasText(ext) || DANGEROUS_EXT.contains(ext) || !EXT_TO_CONTENT_TYPE.containsKey(ext)) {
            throw new AssessmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_FILE_TYPE",
                    "Unsupported file extension: ." + (ext.isEmpty() ? "none" : ext));
        }

        String normFormat = ext.equals("jpg") ? "JPEG" : ext.toUpperCase(Locale.ROOT);
        if (allowedFormatsUpper != null && !allowedFormatsUpper.isEmpty() && !allowedFormatsUpper.contains(normFormat)) {
            throw new AssessmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "DISALLOWED_SUBMISSION_FORMAT",
                    "File format " + normFormat + " is not permitted for this assignment");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "FILE_READ_ERROR", "Unable to read uploaded file");
        }

        if (isExecutableSignature(bytes)) {
            throw new AssessmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "MALICIOUS_FILE_SIGNATURE",
                    "Executable or script content is not permitted");
        }

        switch (ext) {
            case "pdf" -> {
                if (bytes.length < 5 || !(bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-')) {
                    throw new AssessmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "INVALID_FILE_SIGNATURE",
                            "File content does not match a valid PDF signature");
                }
            }
            case "png" -> {
                byte[] sig = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
                if (!startsWith(bytes, sig)) {
                    throw new AssessmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "INVALID_FILE_SIGNATURE",
                            "File content does not match a valid PNG signature");
                }
            }
            case "jpg", "jpeg" -> {
                byte[] sig = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
                if (!startsWith(bytes, sig)) {
                    throw new AssessmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "INVALID_FILE_SIGNATURE",
                            "File content does not match a valid JPEG signature");
                }
            }
            case "docx" -> validateZipStructure(bytes, maxZipEntries, maxZipUncompressedBytes, false);
            case "zip" -> validateZipStructure(bytes, maxZipEntries, maxZipUncompressedBytes, true);
            case "txt", "java" -> {
                for (byte b : bytes) {
                    if (b == 0) {
                        throw new AssessmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "INVALID_TEXT_FILE",
                                "Binary null bytes are not allowed in text/source files");
                    }
                }
                if (ext.equals("txt")) {
                    String preview = new String(bytes, 0, Math.min(bytes.length, 512), StandardCharsets.UTF_8)
                            .toLowerCase(Locale.ROOT);
                    if (preview.contains("<script") || preview.startsWith("<!doctype html")) {
                        throw new AssessmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "DISALLOWED_HTML_CONTENT",
                                "HTML/script content is not allowed in text uploads");
                    }
                }
            }
            default -> throw new AssessmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_FILE_TYPE", "Unsupported format");
        }

        return new ValidatedFile(safeName, ext, EXT_TO_CONTENT_TYPE.get(ext), bytes.length, sha256(bytes), bytes);
    }

    private static void validateZipStructure(byte[] bytes, int maxEntries, long maxUncompressed, boolean blockExecutables) {
        if (bytes.length < 4 || bytes[0] != 'P' || bytes[1] != 'K' || (bytes[2] != 0x03 && bytes[2] != 0x05)) {
            throw new AssessmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "INVALID_FILE_SIGNATURE",
                    "File content does not match a valid ZIP/DOCX container");
        }
        int count = 0;
        long total = 0;
        byte[] buf = new byte[4096];
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                count++;
                if (count > maxEntries) {
                    throw new AssessmentException(HttpStatus.BAD_REQUEST, "ARCHIVE_TOO_MANY_ENTRIES",
                            "Archive exceeds maximum allowed entry count (" + maxEntries + ")");
                }
                String name = entry.getName().replace('\\', '/');
                if (name.startsWith("/") || name.contains("../") || name.equals("..") || name.contains(":")) {
                    throw new AssessmentException(HttpStatus.BAD_REQUEST, "ARCHIVE_PATH_TRAVERSAL",
                            "Archive contains unsafe path traversal entry");
                }
                if (blockExecutables) {
                    String ext = extractExtension(name);
                    if (DANGEROUS_EXT.contains(ext)) {
                        throw new AssessmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "ARCHIVE_DISALLOWED_ENTRY",
                                "Archive contains disallowed executable/script file: " + name);
                    }
                }
                int n;
                while ((n = zis.read(buf)) > 0) {
                    total += n;
                    if (total > maxUncompressed) {
                        throw new AssessmentException(HttpStatus.BAD_REQUEST, "ARCHIVE_TOO_LARGE",
                                "Archive uncompressed size exceeds safety limit");
                    }
                }
                zis.closeEntry();
            }
        } catch (IOException ex) {
            throw new AssessmentException(HttpStatus.BAD_REQUEST, "INVALID_ARCHIVE", "Corrupted or unreadable ZIP/DOCX archive");
        }
    }

    private static boolean isExecutableSignature(byte[] b) {
        if (b.length >= 2 && b[0] == 'M' && b[1] == 'Z') return true;
        if (b.length >= 4 && b[0] == 0x7F && b[1] == 'E' && b[2] == 'L' && b[3] == 'F') return true;
        if (b.length >= 4 && b[0] == (byte) 0xCA && b[1] == (byte) 0xFE && b[2] == (byte) 0xBA && b[3] == (byte) 0xBE) return true;
        return b.length >= 2 && b[0] == '#' && b[1] == '!';
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) return false;
        }
        return true;
    }

    public static String sanitizeFilename(String raw) {
        String name = raw == null ? "file" : raw.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) name = name.substring(slash + 1);
        name = name.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (name.isBlank() || name.equals(".") || name.equals("..")) name = "upload.bin";
        if (name.length() > 120) {
            String ext = extractExtension(name);
            name = name.substring(0, 100) + (ext.isEmpty() ? "" : "." + ext);
        }
        return name;
    }

    public static String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) return "";
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
