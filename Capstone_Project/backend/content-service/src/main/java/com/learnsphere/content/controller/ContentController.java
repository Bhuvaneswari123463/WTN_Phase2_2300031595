package com.learnsphere.content.controller;

import com.learnsphere.content.dto.request.LessonRequest;
import com.learnsphere.content.dto.request.ReorderLessonsRequest;
import com.learnsphere.content.dto.response.ContentResponses.LessonResponse;
import com.learnsphere.content.dto.response.ContentResponses.MaterialResponse;
import com.learnsphere.content.dto.response.ContentResponses.StreamTicketResponse;
import com.learnsphere.content.dto.response.ContentResponses.ThumbnailUploadResponse;
import com.learnsphere.content.service.ContentService;
import com.learnsphere.content.service.ContentService.OpenedAsset;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/api/content")
@Tag(name = "Lessons & Learning Materials", description = "Lesson catalog, MinIO uploads, thumbnails, and HTTP 206 video streaming")
public class ContentController {

    private final ContentService contentService;

    public ContentController(ContentService contentService) {
        this.contentService = contentService;
    }

    // ---------------- Lessons ----------------

    @PostMapping("/lessons")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    @Operation(summary = "Create a draft lesson inside a course section")
    public ResponseEntity<LessonResponse> createLesson(@Valid @RequestBody LessonRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(contentService.createLesson(auth.getName(), role(auth), request));
    }

    @GetMapping("/lessons/{lessonId}")
    @Operation(summary = "Get lesson details (owner, admin, enrolled student, or public preview)")
    public ResponseEntity<LessonResponse> getLesson(@PathVariable String lessonId, Authentication auth) {
        return ResponseEntity.ok(contentService.getLesson(lessonId, auth.getName(), role(auth)));
    }

    @PutMapping("/lessons/{lessonId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<LessonResponse> updateLesson(
            @PathVariable String lessonId, @Valid @RequestBody LessonRequest request, Authentication auth) {
        return ResponseEntity.ok(contentService.updateLesson(lessonId, auth.getName(), role(auth), request));
    }

    @DeleteMapping("/lessons/{lessonId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<Void> deleteLesson(@PathVariable String lessonId, Authentication auth) {
        contentService.deleteLesson(lessonId, auth.getName(), role(auth));
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/lessons/{lessonId}/publish")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<LessonResponse> publishLesson(
            @PathVariable String lessonId,
            @RequestBody(required = false) Map<String, Boolean> body,
            Authentication auth) {
        boolean published = body == null || !body.containsKey("published") || Boolean.TRUE.equals(body.get("published"));
        return ResponseEntity.ok(contentService.setLessonPublished(lessonId, auth.getName(), role(auth), published));
    }

    @GetMapping("/courses/{courseId}/lessons")
    public ResponseEntity<List<LessonResponse>> listCourseLessons(@PathVariable String courseId, Authentication auth) {
        return ResponseEntity.ok(contentService.listCourseLessons(courseId, auth.getName(), role(auth)));
    }

    @GetMapping("/sections/{sectionId}/lessons")
    public ResponseEntity<List<LessonResponse>> listSectionLessons(@PathVariable String sectionId, Authentication auth) {
        return ResponseEntity.ok(contentService.listSectionLessons(sectionId, auth.getName(), role(auth)));
    }

    @PatchMapping("/sections/{sectionId}/reorder")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<List<LessonResponse>> reorderSectionLessons(
            @PathVariable String sectionId, @Valid @RequestBody ReorderLessonsRequest request, Authentication auth) {
        return ResponseEntity.ok(contentService.reorderSectionLessons(sectionId, auth.getName(), role(auth), request));
    }

    // ---------------- Public Catalog Outline & Previews ----------------

    @GetMapping("/public/courses/{courseId}/outline")
    public ResponseEntity<List<LessonResponse>> publicOutline(@PathVariable String courseId) {
        return ResponseEntity.ok(contentService.listPublicCourseOutline(courseId));
    }

    @GetMapping("/public/lessons/{lessonId}")
    public ResponseEntity<LessonResponse> publicPreviewLesson(@PathVariable String lessonId) {
        return ResponseEntity.ok(contentService.getPublicPreviewLesson(lessonId));
    }

    @GetMapping("/public/lessons/{lessonId}/preview/{fileId}")
    public ResponseEntity<StreamingResponseBody> publicPreviewStream(
            @PathVariable String lessonId,
            @PathVariable String fileId,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader) {
        OpenedAsset asset = contentService.openPublicPreviewFile(lessonId, fileId);
        return buildStreamResponse(asset, rangeHeader, false);
    }

    // ---------------- Materials & Thumbnails ----------------

    @PostMapping(value = "/lessons/{lessonId}/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<MaterialResponse> uploadMaterial(
            @PathVariable String lessonId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "downloadable", required = false) Boolean downloadable,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                contentService.uploadLessonMaterial(lessonId, auth.getName(), role(auth), file, title, description, downloadable));
    }

    @PostMapping(value = "/courses/{courseId}/thumbnail", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<ThumbnailUploadResponse> uploadThumbnail(
            @PathVariable String courseId,
            @RequestParam("file") MultipartFile file,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                contentService.uploadCourseThumbnail(courseId, auth.getName(), role(auth), file));
    }

    @GetMapping("/public/thumbnails/{assetId}")
    public ResponseEntity<StreamingResponseBody> getThumbnail(@PathVariable String assetId) {
        OpenedAsset asset = contentService.openPublicAsset(assetId, "COURSE_THUMBNAIL");
        StreamingResponseBody body = out -> {
            try (InputStream is = contentService.openRange(asset, 0, asset.fileSizeBytes())) {
                is.transferTo(out);
            }
        };
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(asset.contentType()))
                .contentLength(asset.fileSizeBytes())
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
                .body(body);
    }

    @DeleteMapping("/files/{fileId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public ResponseEntity<Void> deleteFile(@PathVariable String fileId, Authentication auth) {
        contentService.deleteFile(fileId, auth.getName(), role(auth));
        return ResponseEntity.noContent().build();
    }

    // ---------------- Secure Streaming & Downloads ----------------

    @PostMapping("/files/{fileId}/stream-ticket")
    public ResponseEntity<StreamTicketResponse> issueStreamTicket(@PathVariable String fileId, Authentication auth) {
        return ResponseEntity.ok(contentService.issueStreamTicket(fileId, auth.getName(), role(auth)));
    }

    @GetMapping("/public/stream/{fileId}")
    public ResponseEntity<StreamingResponseBody> streamWithTicket(
            @PathVariable String fileId,
            @RequestParam("ticket") String ticket,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader) {
        OpenedAsset asset = contentService.openTicketedStream(fileId, ticket);
        return buildStreamResponse(asset, rangeHeader, false);
    }

    @GetMapping("/files/{fileId}/stream")
    public ResponseEntity<StreamingResponseBody> streamFile(
            @PathVariable String fileId,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader,
            Authentication auth) {
        OpenedAsset asset = contentService.openAuthorizedAsset(fileId, auth.getName(), role(auth));
        return buildStreamResponse(asset, rangeHeader, false);
    }

    @GetMapping("/files/{fileId}/download")
    public ResponseEntity<StreamingResponseBody> downloadFile(@PathVariable String fileId, Authentication auth) {
        OpenedAsset asset = contentService.openAuthorizedAsset(fileId, auth.getName(), role(auth));
        return buildStreamResponse(asset, null, true);
    }

    // ---------------- HTTP 206 Range Helper ----------------

    private ResponseEntity<StreamingResponseBody> buildStreamResponse(
            OpenedAsset asset, String rangeHeader, boolean forceAttachment) {
        long fileSize = asset.fileSizeBytes();
        MediaType mediaType = MediaType.parseMediaType(asset.contentType());

        if (forceAttachment) {
            StreamingResponseBody body = out -> {
                try (InputStream is = contentService.openRange(asset, 0, fileSize)) {
                    is.transferTo(out);
                }
            };
            ContentDisposition disp = ContentDisposition.attachment().filename(asset.originalFilename()).build();
            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .contentLength(fileSize)
                    .header(HttpHeaders.CONTENT_DISPOSITION, disp.toString())
                    .header("X-Content-Type-Options", "nosniff")
                    .body(body);
        }

        if (!StringUtils.hasText(rangeHeader)) {
            StreamingResponseBody body = out -> {
                try (InputStream is = contentService.openRange(asset, 0, fileSize)) {
                    is.transferTo(out);
                }
            };
            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .contentLength(fileSize)
                    .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                    .header("X-Content-Type-Options", "nosniff")
                    .body(body);
        }

        long[] parsed = parseByteRange(rangeHeader.trim(), fileSize);
        if (parsed == null) {
            return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                    .header(HttpHeaders.CONTENT_RANGE, "bytes */" + fileSize)
                    .build();
        }
        long start = parsed[0];
        long end = parsed[1];
        long length = end - start + 1;

        StreamingResponseBody body = out -> {
            try (InputStream is = contentService.openRange(asset, start, length)) {
                is.transferTo(out);
            }
        };
        return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                .contentType(mediaType)
                .contentLength(length)
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .header(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + fileSize)
                .header("X-Content-Type-Options", "nosniff")
                .body(body);
    }

    static long[] parseByteRange(String header, long fileSize) {
        if (!header.startsWith("bytes=") || fileSize <= 0) return null;
        String spec = header.substring(6).trim();
        if (spec.contains(",")) return null; // multi-range not supported
        int dash = spec.indexOf('-');
        if (dash < 0) return null;
        String startStr = spec.substring(0, dash).trim();
        String endStr = spec.substring(dash + 1).trim();
        try {
            long start;
            long end;
            if (startStr.isEmpty()) {
                long suffix = Long.parseLong(endStr);
                if (suffix <= 0) return null;
                start = Math.max(0, fileSize - suffix);
                end = fileSize - 1;
            } else {
                start = Long.parseLong(startStr);
                end = endStr.isEmpty() ? fileSize - 1 : Math.min(Long.parseLong(endStr), fileSize - 1);
            }
            if (start < 0 || start >= fileSize || end < start) return null;
            return new long[]{start, end};
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String role(Authentication auth) {
        if (auth == null) return "";
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .findFirst()
                .orElse("");
    }
}
