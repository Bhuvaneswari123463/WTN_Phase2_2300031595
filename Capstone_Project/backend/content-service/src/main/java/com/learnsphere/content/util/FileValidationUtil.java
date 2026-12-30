package com.learnsphere.content.util;

import com.learnsphere.content.exception.ContentException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;

public final class FileValidationUtil {

    private static final Set<String> DANGEROUS_EXTENSIONS = Set.of(
            "exe", "bat", "cmd", "sh", "ps1", "js", "vbs", "jar", "war", "msi", "dll", "so", "php", "py", "html", "svg");

    private FileValidationUtil() {
    }

    public record ValidatedFile(String detectedMime, String extension, String sanitizedName) {
    }

    public static ValidatedFile validateMaterial(byte[] header, long sizeBytes, String originalFilename,
                                                 long maxVideoBytes, long maxDocumentBytes) {
        String ext = extractExtension(originalFilename);
        if (DANGEROUS_EXTENSIONS.contains(ext)) {
            throw new ContentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                    "Executable or script files are not allowed");
        }
        if (isExecutableSignature(header)) {
            throw new ContentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                    "Detected executable binary signature; upload rejected");
        }

        // MP4: ISO BMFF 'ftyp' box at offset 4
        if (isMp4(header)) {
            ensureSize(sizeBytes, maxVideoBytes, "Video exceeds maximum allowed size");
            return new ValidatedFile("video/mp4", "mp4", sanitizeFilename(originalFilename, "mp4"));
        }
        // WebM: EBML header 1A 45 DF A3
        if (isWebm(header)) {
            ensureSize(sizeBytes, maxVideoBytes, "Video exceeds maximum allowed size");
            return new ValidatedFile("video/webm", "webm", sanitizeFilename(originalFilename, "webm"));
        }
        // PDF: %PDF-
        if (isPdf(header)) {
            ensureSize(sizeBytes, maxDocumentBytes, "Document exceeds maximum allowed size");
            return new ValidatedFile("application/pdf", "pdf", sanitizeFilename(originalFilename, "pdf"));
        }
        // DOCX / PPTX (ZIP container PK\x03\x04 with matching extension)
        if (isZipContainer(header) && ("docx".equals(ext) || "pptx".equals(ext))) {
            ensureSize(sizeBytes, maxDocumentBytes, "Document exceeds maximum allowed size");
            String mime = "docx".equals(ext)
                    ? "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    : "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            return new ValidatedFile(mime, ext, sanitizeFilename(originalFilename, ext));
        }
        // Images (PNG / JPEG / WebP) as downloadable/inline reference assets
        String img = detectImageMime(header);
        if (img != null) {
            ensureSize(sizeBytes, maxDocumentBytes, "Image exceeds maximum allowed size");
            String imgExt = switch (img) {
                case "image/png" -> "png";
                case "image/jpeg" -> "jpg";
                default -> "webp";
            };
            return new ValidatedFile(img, imgExt, sanitizeFilename(originalFilename, imgExt));
        }
        // Plain text (.txt only, no NUL bytes)
        if ("txt".equals(ext) && isSafePlainText(header)) {
            ensureSize(sizeBytes, maxDocumentBytes, "Text document exceeds maximum allowed size");
            return new ValidatedFile("text/plain;charset=UTF-8", "txt", sanitizeFilename(originalFilename, "txt"));
        }

        throw new ContentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                "Unsupported file type or signature mismatch. Allowed: MP4, WebM, PDF, DOCX, PPTX, TXT, PNG, JPEG, WebP");
    }

    public static ValidatedFile validateImageOnly(byte[] header, long sizeBytes, String originalFilename, long maxBytes) {
        String mime = detectImageMime(header);
        if (mime == null) {
            throw new ContentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                    "Only valid PNG, JPEG, or WebP images are allowed");
        }
        ensureSize(sizeBytes, maxBytes, "Image exceeds maximum allowed size");
        String ext = switch (mime) {
            case "image/png" -> "png";
            case "image/jpeg" -> "jpg";
            default -> "webp";
        };
        return new ValidatedFile(mime, ext, sanitizeFilename(originalFilename, ext));
    }

    public static String detectImageMime(byte[] d) {
        if (d.length >= 8
                && (d[0] & 0xFF) == 0x89 && d[1] == 0x50 && d[2] == 0x4E && d[3] == 0x47
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return "image/png";
        }
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (d.length >= 12
                && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    public static boolean isMp4(byte[] d) {
        return d.length >= 12 && d[4] == 'f' && d[5] == 't' && d[6] == 'y' && d[7] == 'p';
    }

    public static boolean isWebm(byte[] d) {
        return d.length >= 4 && (d[0] & 0xFF) == 0x1A && d[1] == 0x45 && (d[2] & 0xFF) == 0xDF && (d[3] & 0xFF) == 0xA3;
    }

    public static boolean isPdf(byte[] d) {
        return d.length >= 5 && d[0] == '%' && d[1] == 'P' && d[2] == 'D' && d[3] == 'F' && d[4] == '-';
    }

    public static boolean isZipContainer(byte[] d) {
        return d.length >= 4 && d[0] == 'P' && d[1] == 'K' && d[2] == 0x03 && d[3] == 0x04;
    }

    private static boolean isExecutableSignature(byte[] d) {
        if (d.length >= 2 && d[0] == 'M' && d[1] == 'Z') return true; // PE/EXE
        if (d.length >= 4 && d[0] == 0x7F && d[1] == 'E' && d[2] == 'L' && d[3] == 'F') return true; // ELF
        if (d.length >= 2 && d[0] == '#' && d[1] == '!') return true; // Shell script
        return false;
    }

    private static boolean isSafePlainText(byte[] d) {
        int check = Math.min(d.length, 512);
        for (int i = 0; i < check; i++) {
            if (d[i] == 0) return false;
        }
        String sample = new String(d, 0, check, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        return !sample.contains("<script");
    }

    private static void ensureSize(long actual, long max, String msg) {
        if (actual <= 0) {
            throw new ContentException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Uploaded file is empty");
        }
        if (actual > max) {
            throw new ContentException(HttpStatus.PAYLOAD_TOO_LARGE, "PAYLOAD_TOO_LARGE", msg);
        }
    }

    public static String extractExtension(String filename) {
        if (filename == null) return "";
        String norm = filename.replace('\\', '/');
        int slash = norm.lastIndexOf('/');
        String base = slash >= 0 ? norm.substring(slash + 1) : norm;
        int dot = base.lastIndexOf('.');
        return dot >= 0 && dot < base.length() - 1 ? base.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
    }

    public static String sanitizeFilename(String original, String fallbackExt) {
        String raw = original == null ? "file." + fallbackExt : original.replace('\\', '/');
        int slash = raw.lastIndexOf('/');
        if (slash >= 0) raw = raw.substring(slash + 1);
        String cleaned = raw.replaceAll("[^A-Za-z0-9._-]", "_");
        if (cleaned.isBlank() || cleaned.equals(".") || cleaned.equals("..")) {
            return "file." + fallbackExt;
        }
        return cleaned.length() > 100 ? cleaned.substring(cleaned.length() - 100) : cleaned;
    }
}
