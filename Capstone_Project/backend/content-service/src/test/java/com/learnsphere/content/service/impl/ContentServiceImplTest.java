package com.learnsphere.content.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.learnsphere.content.client.CourseServiceClient;
import com.learnsphere.content.client.EnrollmentServiceClient;
import com.learnsphere.content.dto.request.LessonRequest;
import com.learnsphere.content.dto.request.ReorderLessonsRequest;
import com.learnsphere.content.dto.response.ContentResponses.LessonResponse;
import com.learnsphere.content.entity.Lesson;
import com.learnsphere.content.entity.LessonMaterial;
import com.learnsphere.content.entity.LessonType;
import com.learnsphere.content.entity.MaterialAsset;
import com.learnsphere.content.exception.ContentException;
import com.learnsphere.content.repository.LessonMaterialRepository;
import com.learnsphere.content.repository.LessonPublicationHistoryRepository;
import com.learnsphere.content.repository.LessonRepository;
import com.learnsphere.content.repository.MaterialAssetRepository;
import com.learnsphere.content.security.StreamTicketService;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class ContentServiceImplTest {

    @Mock private LessonRepository lessonRepository;
    @Mock private LessonMaterialRepository lessonMaterialRepository;
    @Mock private LessonPublicationHistoryRepository historyRepository;
    @Mock private MaterialAssetRepository assetRepository;
    @Mock private MinioClient minioClient;
    @Mock private CourseServiceClient courseServiceClient;
    @Mock private EnrollmentServiceClient enrollmentServiceClient;
    @Mock private ContentSyncCoordinator syncCoordinator;
    @Mock private StreamTicketService ticketService;

    private ContentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ContentServiceImpl(
                lessonRepository, lessonMaterialRepository, historyRepository, assetRepository,
                minioClient, courseServiceClient, enrollmentServiceClient, syncCoordinator, ticketService,
                "learnsphere-materials", 209715200L, 26214400L, 5242880L);
    }

    private Lesson makeLesson(String id, String courseId, String sectionId, int pos, boolean published, boolean preview) {
        Lesson l = new Lesson();
        l.setId(id); l.setCourseId(courseId); l.setSectionId(sectionId);
        l.setTitle("Lesson " + id); l.setLessonType(LessonType.TEXT);
        l.setPosition(pos); l.setPublished(published); l.setPreviewEnabled(preview);
        l.setCreatedAt(Instant.now()); l.setUpdatedAt(Instant.now());
        return l;
    }

    @Test
    void createLessonRejectsNonOwnerAndInvalidSection() {
        when(courseServiceClient.checkOwnership("c-1", "inst-other"))
                .thenReturn(new CourseServiceClient.CourseOwnershipDto("c-1", "inst-other", false));
        assertThatThrownBy(() -> service.createLesson("inst-other", "INSTRUCTOR",
                new LessonRequest("c-1", "s-1", "Intro", null, LessonType.TEXT, "Body", 0, true, false)))
                .isInstanceOf(ContentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.FORBIDDEN);

        when(courseServiceClient.checkOwnership("c-1", "inst-1"))
                .thenReturn(new CourseServiceClient.CourseOwnershipDto("c-1", "inst-1", true));
        when(courseServiceClient.validateSection("c-1", "bad-sec"))
                .thenReturn(new CourseServiceClient.SectionValidationDto("c-1", "bad-sec", false));
        assertThatThrownBy(() -> service.createLesson("inst-1", "INSTRUCTOR",
                new LessonRequest("c-1", "bad-sec", "Intro", null, LessonType.TEXT, "Body", 0, true, false)))
                .isInstanceOf(ContentException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_SECTION");
    }

    @Test
    void createPublishAndReorderLessonsSyncToProjections() {
        when(courseServiceClient.checkOwnership("c-1", "inst-1"))
                .thenReturn(new CourseServiceClient.CourseOwnershipDto("c-1", "inst-1", true));
        when(courseServiceClient.validateSection("c-1", "s-1"))
                .thenReturn(new CourseServiceClient.SectionValidationDto("c-1", "s-1", true));
        when(lessonRepository.countBySectionId("s-1")).thenReturn(0L);
        when(lessonRepository.saveAndFlush(any(Lesson.class))).thenAnswer(inv -> inv.getArgument(0));
        when(lessonMaterialRepository.findByLessonIdOrderByDisplayOrderAsc(anyString())).thenReturn(List.of());

        LessonResponse created = service.createLesson("inst-1", "INSTRUCTOR",
                new LessonRequest("c-1", "s-1", "Intro to Java", "Basics", LessonType.TEXT, "Hello Java", 600, true, true));
        assertThat(created.published()).isFalse();
        verify(syncCoordinator).syncAll("c-1", null);

        Lesson l1 = makeLesson("l-1", "c-1", "s-1", 0, true, false);
        Lesson l2 = makeLesson("l-2", "c-1", "s-1", 1, true, false);
        when(lessonRepository.findBySectionIdOrderByPositionAsc("s-1")).thenReturn(List.of(l1, l2));
        when(lessonRepository.save(any(Lesson.class))).thenAnswer(inv -> inv.getArgument(0));

        List<LessonResponse> reordered = service.reorderSectionLessons("s-1", "inst-1", "INSTRUCTOR",
                new ReorderLessonsRequest(List.of("l-2", "l-1")));
        assertThat(reordered).extracting(LessonResponse::id).containsExactly("l-2", "l-1");
        assertThat(reordered.get(0).position()).isEqualTo(0);
    }

    @Test
    void uploadCleansUpMinioObjectWhenDbSaveFails() throws Exception {
        Lesson lesson = makeLesson("l-1", "c-1", "s-1", 0, false, false);
        when(lessonRepository.findById("l-1")).thenReturn(Optional.of(lesson));
        when(courseServiceClient.checkOwnership("c-1", "inst-1"))
                .thenReturn(new CourseServiceClient.CourseOwnershipDto("c-1", "inst-1", true));
        when(assetRepository.saveAndFlush(any(MaterialAsset.class)))
                .thenThrow(new RuntimeException("DB outage"));

        byte[] pdf = "%PDF-1.7\nsample content".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile file = new MockMultipartFile("file", "notes.pdf", "application/pdf", pdf);

        assertThatThrownBy(() -> service.uploadLessonMaterial("l-1", "inst-1", "INSTRUCTOR", file, "Notes", null, true))
                .isInstanceOf(RuntimeException.class);
        verify(minioClient).removeObject(any(RemoveObjectArgs.class));
    }

    @Test
    void materialAccessAllowsPreviewAndEnrolledButBlocksUnenrolled() {
        Lesson privateLesson = makeLesson("l-priv", "c-1", "s-1", 0, true, false);
        MaterialAsset asset = new MaterialAsset();
        asset.setId("a-1"); asset.setCourseId("c-1"); asset.setLessonId("l-priv");
        asset.setAssetScope("LESSON_MATERIAL"); asset.setStorageBucket("learnsphere-materials");
        asset.setStorageKey("k"); asset.setContentType("application/pdf"); asset.setOriginalFilename("a.pdf");
        asset.setFileSizeBytes(100);
        LessonMaterial lm = new LessonMaterial();
        lm.setLesson(privateLesson); lm.setAsset(asset);

        when(assetRepository.findById("a-1")).thenReturn(Optional.of(asset));
        when(lessonMaterialRepository.findByAssetId("a-1")).thenReturn(Optional.of(lm));
        when(enrollmentServiceClient.checkEnrollment("stu-un", "c-1"))
                .thenReturn(new EnrollmentServiceClient.EnrollmentCheckDto(false, "", ""));
        assertThatThrownBy(() -> service.openAuthorizedAsset("a-1", "stu-un", "STUDENT"))
                .isInstanceOf(ContentException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.FORBIDDEN);

        when(enrollmentServiceClient.checkEnrollment("stu-ok", "c-1"))
                .thenReturn(new EnrollmentServiceClient.EnrollmentCheckDto(true, "e-1", "ACTIVE"));
        assertThat(service.openAuthorizedAsset("a-1", "stu-ok", "STUDENT").assetId()).isEqualTo("a-1");

        privateLesson.setPreviewEnabled(true);
        assertThat(service.openAuthorizedAsset("a-1", "anyone", "STUDENT").assetId()).isEqualTo("a-1");
    }
}
