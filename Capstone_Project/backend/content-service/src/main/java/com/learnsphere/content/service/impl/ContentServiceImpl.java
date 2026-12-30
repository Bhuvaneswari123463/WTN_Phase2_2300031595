package com.learnsphere.content.service.impl;

import com.learnsphere.content.client.CourseServiceClient;
import com.learnsphere.content.client.EnrollmentServiceClient;
import com.learnsphere.content.dto.request.LessonRequest;
import com.learnsphere.content.dto.request.ReorderLessonsRequest;
import com.learnsphere.content.dto.response.ContentResponses.LessonResponse;
import com.learnsphere.content.dto.response.ContentResponses.MaterialResponse;
import com.learnsphere.content.dto.response.ContentResponses.StreamTicketResponse;
import com.learnsphere.content.dto.response.ContentResponses.ThumbnailUploadResponse;
import com.learnsphere.content.entity.Lesson;
import com.learnsphere.content.entity.LessonMaterial;
import com.learnsphere.content.entity.LessonPublicationHistory;
import com.learnsphere.content.entity.MaterialAsset;
import com.learnsphere.content.exception.ContentException;
import com.learnsphere.content.repository.LessonMaterialRepository;
import com.learnsphere.content.repository.LessonPublicationHistoryRepository;
import com.learnsphere.content.repository.LessonRepository;
import com.learnsphere.content.repository.MaterialAssetRepository;
import com.learnsphere.content.security.StreamTicketService;
import com.learnsphere.content.service.ContentService;
import com.learnsphere.content.util.FileValidationUtil;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ContentServiceImpl implements ContentService {

    private static final Logger log = LoggerFactory.getLogger(ContentServiceImpl.class);

    private final LessonRepository lessonRepository;
    private final LessonMaterialRepository lessonMaterialRepository;
    private final LessonPublicationHistoryRepository historyRepository;
    private final MaterialAssetRepository assetRepository;
    private final MinioClient minioClient;
    private final CourseServiceClient courseServiceClient;
    private final EnrollmentServiceClient enrollmentServiceClient;
    private final ContentSyncCoordinator syncCoordinator;
    private final StreamTicketService ticketService;
    private final String bucket;
    private final long maxVideoBytes;
    private final long maxDocumentBytes;
    private final long maxThumbnailBytes;

    public ContentServiceImpl(
            LessonRepository lessonRepository,
            LessonMaterialRepository lessonMaterialRepository,
            LessonPublicationHistoryRepository historyRepository,
            MaterialAssetRepository assetRepository,
            MinioClient minioClient,
            CourseServiceClient courseServiceClient,
            EnrollmentServiceClient enrollmentServiceClient,
            ContentSyncCoordinator syncCoordinator,
            StreamTicketService ticketService,
            @Value("${learnsphere.minio.bucket:learnsphere-materials}") String bucket,
            @Value("${learnsphere.upload.max-video-bytes:209715200}") long maxVideoBytes,
            @Value("${learnsphere.upload.max-document-bytes:26214400}") long maxDocumentBytes,
            @Value("${learnsphere.upload.max-thumbnail-bytes:5242880}") long maxThumbnailBytes
    ) {
        this.lessonRepository = lessonRepository;
        this.lessonMaterialRepository = lessonMaterialRepository;
        this.historyRepository = historyRepository;
        this.assetRepository = assetRepository;
        this.minioClient = minioClient;
        this.courseServiceClient = courseServiceClient;
        this.enrollmentServiceClient = enrollmentServiceClient;
        this.syncCoordinator = syncCoordinator;
        this.ticketService = ticketService;
        this.bucket = bucket;
        this.maxVideoBytes = maxVideoBytes;
        this.maxDocumentBytes = maxDocumentBytes;
        this.maxThumbnailBytes = maxThumbnailBytes;
    }

    // ---------------- Lessons ----------------

    @Override
    @Transactional
    public LessonResponse createLesson(String actorId, String actorRole, LessonRequest request) {
        requireCourseManager(request.courseId(), actorId, actorRole);
        requireValidSection(request.courseId(), request.sectionId());

        int nextPos = (int) lessonRepository.countBySectionId(request.sectionId());
        Instant now = Instant.now();
        Lesson lesson = new Lesson();
        lesson.setId(UUID.randomUUID().toString());
        lesson.setCourseId(request.courseId().trim());
        lesson.setSectionId(request.sectionId().trim());
        lesson.setTitle(request.title().trim());
        lesson.setDescription(blankToNull(request.description()));
        lesson.setLessonType(request.lessonType());
        lesson.setTextContent(request.textContent());
        lesson.setVideoDurationSeconds(request.videoDurationSeconds() == null ? 0 : request.videoDurationSeconds());
        lesson.setPosition(nextPos);
        lesson.setRequiredForCompletion(request.requiredForCompletion() == null || request.requiredForCompletion());
        lesson.setPreviewEnabled(Boolean.TRUE.equals(request.previewEnabled()));
        lesson.setPublished(false);
        lesson.setCreatedAt(now);
        lesson.setUpdatedAt(now);
        lesson = lessonRepository.saveAndFlush(lesson);

        recordHistory(lesson, null, false, actorId, actorRole, "Lesson created as draft");
        syncCoordinator.syncAll(lesson.getCourseId(), null);
        return toResponse(lesson, true);
    }

    @Override
    @Transactional(readOnly = true)
    public LessonResponse getLesson(String lessonId, String actorId, String actorRole) {
        Lesson lesson = requireLesson(lessonId);
        if (canManageCourse(lesson.getCourseId(), actorId, actorRole)) {
            return toResponse(lesson, true);
        }
        if (lesson.isPublished() && (lesson.isPreviewEnabled() || isStudentEnrolled(actorId, lesson.getCourseId()))) {
            return toResponse(lesson, true);
        }
        throw new ContentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                "Enrollment or course ownership required to view this lesson");
    }

    @Override
    @Transactional
    public LessonResponse updateLesson(String lessonId, String actorId, String actorRole, LessonRequest request) {
        Lesson lesson = requireLesson(lessonId);
        requireCourseManager(lesson.getCourseId(), actorId, actorRole);
        if (!lesson.getCourseId().equals(request.courseId())) {
            throw new ContentException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Cannot move lesson to another course");
        }
        if (!lesson.getSectionId().equals(request.sectionId())) {
            requireValidSection(lesson.getCourseId(), request.sectionId());
            lesson.setSectionId(request.sectionId().trim());
            lesson.setPosition((int) lessonRepository.countBySectionId(request.sectionId()));
        }
        lesson.setTitle(request.title().trim());
        lesson.setDescription(blankToNull(request.description()));
        lesson.setLessonType(request.lessonType());
        lesson.setTextContent(request.textContent());
        if (request.videoDurationSeconds() != null) {
            lesson.setVideoDurationSeconds(request.videoDurationSeconds());
        }
        if (request.requiredForCompletion() != null) {
            lesson.setRequiredForCompletion(request.requiredForCompletion());
        }
        if (request.previewEnabled() != null) {
            lesson.setPreviewEnabled(request.previewEnabled());
        }
        lesson.setUpdatedAt(Instant.now());
        lesson = lessonRepository.saveAndFlush(lesson);
        syncCoordinator.syncAll(lesson.getCourseId(), null);
        return toResponse(lesson, true);
    }

    @Override
    @Transactional
    public void deleteLesson(String lessonId, String actorId, String actorRole) {
        Lesson lesson = requireLesson(lessonId);
        requireCourseManager(lesson.getCourseId(), actorId, actorRole);
        String courseId = lesson.getCourseId();
        String sectionId = lesson.getSectionId();

        List<LessonMaterial> mats = lessonMaterialRepository.findByLessonIdOrderByDisplayOrderAsc(lessonId);
        for (LessonMaterial lm : mats) {
            deleteMinioQuietly(lm.getAsset().getStorageBucket(), lm.getAsset().getStorageKey());
        }
        lessonRepository.delete(lesson);
        lessonRepository.flush();

        List<Lesson> remaining = lessonRepository.findBySectionIdOrderByPositionAsc(sectionId);
        applyPositionsTwoPhase(remaining);
        syncCoordinator.syncAll(courseId, null);
    }

    @Override
    @Transactional
    public LessonResponse setLessonPublished(String lessonId, String actorId, String actorRole, boolean published) {
        Lesson lesson = requireLesson(lessonId);
        requireCourseManager(lesson.getCourseId(), actorId, actorRole);
        boolean prev = lesson.isPublished();
        lesson.setPublished(published);
        if (published && lesson.getPublishedAt() == null) {
            lesson.setPublishedAt(Instant.now());
        }
        lesson.setUpdatedAt(Instant.now());
        lesson = lessonRepository.saveAndFlush(lesson);
        recordHistory(lesson, prev, published, actorId, actorRole,
                published ? "Lesson published" : "Lesson unpublished");
        syncCoordinator.syncAll(lesson.getCourseId(), null);
        return toResponse(lesson, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LessonResponse> listCourseLessons(String courseId, String actorId, String actorRole) {
        if (canManageCourse(courseId, actorId, actorRole)) {
            return lessonRepository.findByCourseIdOrderBySectionIdAscPositionAsc(courseId).stream()
                    .map(l -> toResponse(l, true))
                    .toList();
        }
        if (isStudentEnrolled(actorId, courseId)) {
            return lessonRepository.findByCourseIdAndPublishedTrueOrderBySectionIdAscPositionAsc(courseId).stream()
                    .map(l -> toResponse(l, true))
                    .toList();
        }
        throw new ContentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                "Enrollment or course ownership required to view course lessons");
    }

    @Override
    @Transactional(readOnly = true)
    public List<LessonResponse> listSectionLessons(String sectionId, String actorId, String actorRole) {
        List<Lesson> lessons = lessonRepository.findBySectionIdOrderByPositionAsc(sectionId);
        if (lessons.isEmpty()) {
            return List.of();
        }
        String courseId = lessons.get(0).getCourseId();
        boolean manager = canManageCourse(courseId, actorId, actorRole);
        if (!manager && !isStudentEnrolled(actorId, courseId)) {
            throw new ContentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
        }
        return lessons.stream()
                .filter(l -> manager || l.isPublished())
                .map(l -> toResponse(l, true))
                .toList();
    }

    @Override
    @Transactional
    public List<LessonResponse> reorderSectionLessons(
            String sectionId, String actorId, String actorRole, ReorderLessonsRequest request) {
        List<Lesson> existing = lessonRepository.findBySectionIdOrderByPositionAsc(sectionId);
        if (existing.isEmpty()) {
            return List.of();
        }
        String courseId = existing.get(0).getCourseId();
        requireCourseManager(courseId, actorId, actorRole);

        List<String> requestedIds = request.lessonIds();
        if (requestedIds.size() != existing.size()) {
            throw new ContentException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Reorder list must include every lesson in the section");
        }
        Set<String> unique = new HashSet<>(requestedIds);
        if (unique.size() != requestedIds.size()) {
            throw new ContentException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Duplicate lesson IDs provided");
        }
        Map<String, Lesson> byId = new HashMap<>();
        for (Lesson l : existing) {
            byId.put(l.getId(), l);
        }
        List<Lesson> ordered = new ArrayList<>();
        for (String id : requestedIds) {
            Lesson l = byId.get(id);
            if (l == null) {
                throw new ContentException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                        "Lesson ID does not belong to this section: " + id);
            }
            ordered.add(l);
        }
        applyPositionsTwoPhase(ordered);
        return ordered.stream().map(l -> toResponse(l, true)).toList();
    }

    // ---------------- Public Catalog Outline & Preview ----------------

    @Override
    @Transactional(readOnly = true)
    public List<LessonResponse> listPublicCourseOutline(String courseId) {
        // Expose ONLY metadata of published lessons; strip textContent & protected file URLs for non-preview lessons!
        return lessonRepository.findByCourseIdAndPublishedTrueOrderBySectionIdAscPositionAsc(courseId).stream()
                .map(l -> toResponse(l, l.isPreviewEnabled()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LessonResponse getPublicPreviewLesson(String lessonId) {
        Lesson lesson = requireLesson(lessonId);
        if (!lesson.isPublished() || !lesson.isPreviewEnabled()) {
            throw new ContentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "This lesson is not available for public preview");
        }
        return toResponse(lesson, true);
    }

    // ---------------- Materials & Thumbnails ----------------

    @Override
    @Transactional
    public MaterialResponse uploadLessonMaterial(
            String lessonId, String actorId, String actorRole,
            MultipartFile file, String title, String description, Boolean downloadable) {
        Lesson lesson = requireLesson(lessonId);
        requireCourseManager(lesson.getCourseId(), actorId, actorRole);
        if (file == null || file.isEmpty()) {
            throw new ContentException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Uploaded file is required");
        }

        byte[] header = readHeaderBytes(file, 512);
        FileValidationUtil.ValidatedFile validated = FileValidationUtil.validateMaterial(
                header, file.getSize(), file.getOriginalFilename(), maxVideoBytes, maxDocumentBytes);

        String assetId = UUID.randomUUID().toString();
        String storageKey = "courses/" + lesson.getCourseId() + "/lessons/" + lesson.getId()
                + "/" + assetId + "-" + validated.sanitizedName();
        String checksum = streamUploadToMinio(file, storageKey, validated.detectedMime());

        try {
            Instant now = Instant.now();
            MaterialAsset asset = new MaterialAsset();
            asset.setId(assetId);
            asset.setCourseId(lesson.getCourseId());
            asset.setLessonId(lesson.getId());
            asset.setOwnerId(actorId);
            asset.setAssetScope("LESSON_MATERIAL");
            asset.setTitle(StringUtils.hasText(title) ? title.trim() : validated.sanitizedName());
            asset.setDescription(blankToNull(description));
            asset.setOriginalFilename(validated.sanitizedName());
            asset.setStorageBucket(bucket);
            asset.setStorageKey(storageKey);
            asset.setContentType(validated.detectedMime());
            asset.setFileSizeBytes(file.getSize());
            asset.setChecksumSha256(checksum);
            asset.setPreview(lesson.isPreviewEnabled());
            asset.setDisplayOrder((int) lessonMaterialRepository.countByLessonId(lesson.getId()));
            asset.setCreatedAt(now);
            asset.setUpdatedAt(now);
            asset = assetRepository.saveAndFlush(asset);

            LessonMaterial lm = new LessonMaterial();
            lm.setId(UUID.randomUUID().toString());
            lm.setLesson(lesson);
            lm.setAsset(asset);
            lm.setCourseId(lesson.getCourseId());
            lm.setDisplayOrder(asset.getDisplayOrder());
            lm.setDownloadable(downloadable == null || downloadable);
            lm.setCreatedAt(now);
            lm = lessonMaterialRepository.saveAndFlush(lm);

            syncCoordinator.syncAll(lesson.getCourseId(), null);
            return toMaterialResponse(lm, true, lesson.isPreviewEnabled());
        } catch (RuntimeException ex) {
            // Cleanup MinIO object if DB persistence fails (no orphan objects).
            deleteMinioQuietly(bucket, storageKey);
            throw ex;
        }
    }

    @Override
    @Transactional
    public ThumbnailUploadResponse uploadCourseThumbnail(
            String courseId, String actorId, String actorRole, MultipartFile file) {
        requireCourseManager(courseId, actorId, actorRole);
        if (file == null || file.isEmpty()) {
            throw new ContentException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Thumbnail image is required");
        }
        byte[] header = readHeaderBytes(file, 32);
        FileValidationUtil.ValidatedFile validated = FileValidationUtil.validateImageOnly(
                header, file.getSize(), file.getOriginalFilename(), maxThumbnailBytes);

        String assetId = UUID.randomUUID().toString();
        String storageKey = "thumbnails/" + courseId + "/" + assetId + "-" + validated.sanitizedName();
        String checksum = streamUploadToMinio(file, storageKey, validated.detectedMime());

        try {
            Instant now = Instant.now();
            MaterialAsset asset = new MaterialAsset();
            asset.setId(assetId);
            asset.setCourseId(courseId);
            asset.setOwnerId(actorId);
            asset.setAssetScope("COURSE_THUMBNAIL");
            asset.setTitle("Course Thumbnail");
            asset.setOriginalFilename(validated.sanitizedName());
            asset.setStorageBucket(bucket);
            asset.setStorageKey(storageKey);
            asset.setContentType(validated.detectedMime());
            asset.setFileSizeBytes(file.getSize());
            asset.setChecksumSha256(checksum);
            asset.setPreview(true);
            asset.setDisplayOrder(0);
            asset.setCreatedAt(now);
            asset.setUpdatedAt(now);
            assetRepository.saveAndFlush(asset);

            String thumbnailUrl = "/api/content/public/thumbnails/" + assetId;
            syncCoordinator.pushCourseReadiness(courseId, thumbnailUrl);
            return new ThumbnailUploadResponse(assetId, thumbnailUrl, validated.detectedMime(), file.getSize());
        } catch (RuntimeException ex) {
            deleteMinioQuietly(bucket, storageKey);
            throw ex;
        }
    }

    @Override
    @Transactional
    public void deleteFile(String fileId, String actorId, String actorRole) {
        MaterialAsset asset = assetRepository.findById(fileId)
                .orElseThrow(() -> new ContentException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "File not found"));
        if (asset.getCourseId() != null) {
            requireCourseManager(asset.getCourseId(), actorId, actorRole);
        } else if (!"ADMIN".equals(actorRole) && !asset.getOwnerId().equals(actorId)) {
            throw new ContentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not allowed to delete this file");
        }
        String courseId = asset.getCourseId();
        lessonMaterialRepository.findByAssetId(fileId).ifPresent(lessonMaterialRepository::delete);
        assetRepository.delete(asset);
        assetRepository.flush();
        deleteMinioQuietly(asset.getStorageBucket(), asset.getStorageKey());
        if (courseId != null) {
            syncCoordinator.syncAll(courseId, null);
        }
    }

    // ---------------- Streaming & Downloads ----------------

    @Override
    @Transactional(readOnly = true)
    public StreamTicketResponse issueStreamTicket(String fileId, String actorId, String actorRole) {
        OpenedAsset asset = openAuthorizedAsset(fileId, actorId, actorRole);
        String ticket = ticketService.issueTicket(asset.assetId(), actorId);
        return new StreamTicketResponse(
                asset.assetId(), ticket, "/api/content/public/stream/" + asset.assetId() + "?ticket=" + ticket, 120L);
    }

    @Override
    @Transactional(readOnly = true)
    public OpenedAsset openAuthorizedAsset(String fileId, String actorId, String actorRole) {
        MaterialAsset asset = assetRepository.findById(fileId)
                .orElseThrow(() -> new ContentException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "File not found"));
        if ("COURSE_THUMBNAIL".equals(asset.getAssetScope()) || "USER_AVATAR".equals(asset.getAssetScope())) {
            return toOpenedAsset(asset);
        }
        LessonMaterial lm = lessonMaterialRepository.findByAssetId(fileId).orElse(null);
        Lesson lesson = lm != null ? lm.getLesson() : null;
        if (lesson != null && lesson.isPublished() && lesson.isPreviewEnabled()) {
            return toOpenedAsset(asset);
        }
        if (asset.getCourseId() != null && canManageCourse(asset.getCourseId(), actorId, actorRole)) {
            return toOpenedAsset(asset);
        }
        if (lesson != null && lesson.isPublished() && isStudentEnrolled(actorId, asset.getCourseId())) {
            return toOpenedAsset(asset);
        }
        throw new ContentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                "Enrollment or course ownership required to access this learning material");
    }

    @Override
    @Transactional(readOnly = true)
    public OpenedAsset openPublicAsset(String assetId, String expectedScope) {
        MaterialAsset asset = assetRepository.findByIdAndAssetScope(assetId, expectedScope)
                .orElseThrow(() -> new ContentException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Asset not found"));
        return toOpenedAsset(asset);
    }

    @Override
    @Transactional(readOnly = true)
    public OpenedAsset openTicketedStream(String fileId, String ticket) {
        if (!ticketService.verifyTicket(ticket, fileId)) {
            throw new ContentException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Invalid or expired stream ticket");
        }
        MaterialAsset asset = assetRepository.findById(fileId)
                .orElseThrow(() -> new ContentException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "File not found"));
        return toOpenedAsset(asset);
    }

    @Override
    @Transactional(readOnly = true)
    public OpenedAsset openPublicPreviewFile(String lessonId, String fileId) {
        Lesson lesson = requireLesson(lessonId);
        if (!lesson.isPublished() || !lesson.isPreviewEnabled()) {
            throw new ContentException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not a public preview lesson");
        }
        LessonMaterial lm = lessonMaterialRepository.findByAssetId(fileId)
                .filter(m -> m.getLesson().getId().equals(lessonId))
                .orElseThrow(() -> new ContentException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Preview file not found"));
        return toOpenedAsset(lm.getAsset());
    }

    @Override
    public InputStream openRange(OpenedAsset asset, long offset, long length) {
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(asset.storageBucket())
                    .object(asset.storageKey())
                    .offset(offset)
                    .length(length)
                    .build());
        } catch (Exception ex) {
            log.error("MinIO stream error for key={}: {}", asset.storageKey(), ex.getMessage());
            throw new ContentException(HttpStatus.SERVICE_UNAVAILABLE, "STORAGE_UNAVAILABLE",
                    "Unable to stream file from object storage");
        }
    }

    // ---------------- Helpers ----------------

    private byte[] readHeaderBytes(MultipartFile file, int maxBytes) {
        try (InputStream is = file.getInputStream()) {
            return is.readNBytes(maxBytes);
        } catch (IOException ex) {
            throw new ContentException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Unable to inspect uploaded file");
        }
    }

    private String streamUploadToMinio(MultipartFile file, String storageKey, String contentType) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            try (DigestInputStream dis = new DigestInputStream(file.getInputStream(), md)) {
                minioClient.putObject(PutObjectArgs.builder()
                        .bucket(bucket)
                        .object(storageKey)
                        .stream(dis, file.getSize(), -1)
                        .contentType(contentType)
                        .build());
                return HexFormat.of().formatHex(md.digest());
            }
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        } catch (Exception ex) {
            log.error("MinIO upload failed for key={}: {}", storageKey, ex.getMessage());
            throw new ContentException(HttpStatus.SERVICE_UNAVAILABLE, "STORAGE_UNAVAILABLE",
                    "Object storage is currently unavailable");
        }
    }

    private void deleteMinioQuietly(String targetBucket, String storageKey) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder().bucket(targetBucket).object(storageKey).build());
        } catch (Exception ex) {
            log.warn("Failed cleaning up MinIO object {}/{}: {}", targetBucket, storageKey, ex.getMessage());
        }
    }

    private Lesson requireLesson(String lessonId) {
        return lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ContentException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Lesson not found"));
    }

    private void requireCourseManager(String courseId, String actorId, String actorRole) {
        if (!canManageCourse(courseId, actorId, actorRole)) {
            throw new ContentException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You do not have permission to manage lessons for this course");
        }
    }

    private boolean canManageCourse(String courseId, String actorId, String actorRole) {
        if ("ADMIN".equals(actorRole)) return true;
        if (!"INSTRUCTOR".equals(actorRole) || !StringUtils.hasText(actorId)) return false;
        try {
            CourseServiceClient.CourseOwnershipDto dto = courseServiceClient.checkOwnership(courseId, actorId);
            return dto != null && dto.owner();
        } catch (RuntimeException ex) {
            throw new ContentException(HttpStatus.SERVICE_UNAVAILABLE, "DOWNSTREAM_UNAVAILABLE",
                    "Unable to verify course ownership with CourseService");
        }
    }

    private void requireValidSection(String courseId, String sectionId) {
        try {
            CourseServiceClient.SectionValidationDto dto = courseServiceClient.validateSection(courseId, sectionId);
            if (dto == null || !dto.valid()) {
                throw new ContentException(HttpStatus.BAD_REQUEST, "INVALID_SECTION",
                        "Selected section does not belong to the specified course");
            }
        } catch (ContentException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new ContentException(HttpStatus.SERVICE_UNAVAILABLE, "DOWNSTREAM_UNAVAILABLE",
                    "Unable to validate section with CourseService");
        }
    }

    private boolean isStudentEnrolled(String userId, String courseId) {
        if (!StringUtils.hasText(userId)) return false;
        try {
            EnrollmentServiceClient.EnrollmentCheckDto dto = enrollmentServiceClient.checkEnrollment(userId, courseId);
            return dto != null && dto.enrolled();
        } catch (RuntimeException ex) {
            throw new ContentException(HttpStatus.SERVICE_UNAVAILABLE, "DOWNSTREAM_UNAVAILABLE",
                    "Unable to verify enrollment status with EnrollmentService");
        }
    }

    private void applyPositionsTwoPhase(List<Lesson> ordered) {
        Instant now = Instant.now();
        for (int i = 0; i < ordered.size(); i++) {
            Lesson l = ordered.get(i);
            l.setPosition(10000 + i);
            l.setUpdatedAt(now);
            lessonRepository.save(l);
        }
        lessonRepository.flush();
        for (int i = 0; i < ordered.size(); i++) {
            Lesson l = ordered.get(i);
            l.setPosition(i);
            l.setUpdatedAt(now);
            lessonRepository.save(l);
        }
        lessonRepository.flush();
    }

    private void recordHistory(Lesson l, Boolean from, boolean to, String actorId, String role, String note) {
        LessonPublicationHistory h = new LessonPublicationHistory();
        h.setId(UUID.randomUUID().toString());
        h.setLesson(l);
        h.setFromPublished(from);
        h.setToPublished(to);
        h.setActorId(actorId);
        h.setActorRole(role);
        h.setNote(note);
        h.setCreatedAt(Instant.now());
        historyRepository.save(h);
    }

    private LessonResponse toResponse(Lesson l, boolean includeProtectedContent) {
        List<MaterialResponse> mats = includeProtectedContent
                ? lessonMaterialRepository.findByLessonIdOrderByDisplayOrderAsc(l.getId()).stream()
                        .map(lm -> toMaterialResponse(lm, true, l.isPreviewEnabled()))
                        .toList()
                : List.of();
        return new LessonResponse(
                l.getId(), l.getCourseId(), l.getSectionId(), l.getTitle(), l.getDescription(),
                l.getLessonType(), includeProtectedContent ? l.getTextContent() : null,
                l.getVideoDurationSeconds(), l.getPosition(), l.isRequiredForCompletion(),
                l.isPreviewEnabled(), l.isPublished(), l.getPublishedAt(),
                mats, l.getCreatedAt(), l.getUpdatedAt());
    }

    private MaterialResponse toMaterialResponse(LessonMaterial lm, boolean includeUrls, boolean isPublicPreview) {
        MaterialAsset a = lm.getAsset();
        String ct = a.getContentType();
        String streamUrl = !includeUrls ? null
                : (isPublicPreview
                        ? "/api/content/public/lessons/" + lm.getLesson().getId() + "/preview/" + a.getId()
                        : "/api/content/files/" + a.getId() + "/stream");
        String downloadUrl = !includeUrls ? null : "/api/content/files/" + a.getId() + "/download";
        return new MaterialResponse(
                lm.getId(), a.getId(), a.getTitle(), a.getDescription(), a.getOriginalFilename(),
                ct, a.getFileSizeBytes(), lm.isDownloadable(), lm.getDisplayOrder(),
                ct.startsWith("video/"), "application/pdf".equalsIgnoreCase(ct), ct.startsWith("image/"),
                streamUrl, downloadUrl, lm.getCreatedAt());
    }

    private OpenedAsset toOpenedAsset(MaterialAsset a) {
        return new OpenedAsset(a.getId(), a.getStorageBucket(), a.getStorageKey(),
                a.getContentType(), a.getOriginalFilename(), a.getFileSizeBytes());
    }

    private String blankToNull(String val) {
        return StringUtils.hasText(val) ? val.trim() : null;
    }
}
