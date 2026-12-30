package com.learnsphere.content.service;

import com.learnsphere.content.dto.request.LessonRequest;
import com.learnsphere.content.dto.request.ReorderLessonsRequest;
import com.learnsphere.content.dto.response.ContentResponses.LessonResponse;
import com.learnsphere.content.dto.response.ContentResponses.MaterialResponse;
import com.learnsphere.content.dto.response.ContentResponses.StreamTicketResponse;
import com.learnsphere.content.dto.response.ContentResponses.ThumbnailUploadResponse;
import java.io.InputStream;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface ContentService {

    // Lessons
    LessonResponse createLesson(String actorId, String actorRole, LessonRequest request);
    LessonResponse getLesson(String lessonId, String actorId, String actorRole);
    LessonResponse updateLesson(String lessonId, String actorId, String actorRole, LessonRequest request);
    void deleteLesson(String lessonId, String actorId, String actorRole);
    LessonResponse setLessonPublished(String lessonId, String actorId, String actorRole, boolean published);
    List<LessonResponse> listCourseLessons(String courseId, String actorId, String actorRole);
    List<LessonResponse> listSectionLessons(String sectionId, String actorId, String actorRole);
    List<LessonResponse> reorderSectionLessons(String sectionId, String actorId, String actorRole, ReorderLessonsRequest request);

    // Public catalog outline & preview
    List<LessonResponse> listPublicCourseOutline(String courseId);
    LessonResponse getPublicPreviewLesson(String lessonId);

    // Materials & Thumbnails
    MaterialResponse uploadLessonMaterial(
            String lessonId, String actorId, String actorRole,
            MultipartFile file, String title, String description, Boolean downloadable);
    ThumbnailUploadResponse uploadCourseThumbnail(String courseId, String actorId, String actorRole, MultipartFile file);
    void deleteFile(String fileId, String actorId, String actorRole);

    // Streaming & Downloads
    StreamTicketResponse issueStreamTicket(String fileId, String actorId, String actorRole);
    OpenedAsset openAuthorizedAsset(String fileId, String actorId, String actorRole);
    OpenedAsset openPublicAsset(String assetId, String expectedScope);
    OpenedAsset openTicketedStream(String fileId, String ticket);
    OpenedAsset openPublicPreviewFile(String lessonId, String fileId);
    InputStream openRange(OpenedAsset asset, long offset, long length);

    record OpenedAsset(
            String assetId,
            String storageBucket,
            String storageKey,
            String contentType,
            String originalFilename,
            long fileSizeBytes
    ) {
    }
}
