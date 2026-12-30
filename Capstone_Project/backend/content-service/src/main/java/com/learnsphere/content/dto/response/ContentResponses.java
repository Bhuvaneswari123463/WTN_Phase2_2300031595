package com.learnsphere.content.dto.response;

import com.learnsphere.content.entity.LessonType;
import java.time.Instant;
import java.util.List;

public record ContentResponses() {

    public record MaterialResponse(
            String id,
            String assetId,
            String title,
            String description,
            String originalFilename,
            String contentType,
            long fileSizeBytes,
            boolean downloadable,
            int displayOrder,
            boolean isVideo,
            boolean isPdf,
            boolean isImage,
            String streamUrl,
            String downloadUrl,
            Instant createdAt
    ) {
    }

    public record LessonResponse(
            String id,
            String courseId,
            String sectionId,
            String title,
            String description,
            LessonType lessonType,
            String textContent,
            int videoDurationSeconds,
            int position,
            boolean requiredForCompletion,
            boolean previewEnabled,
            boolean published,
            Instant publishedAt,
            List<MaterialResponse> materials,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record StreamTicketResponse(
            String fileId,
            String ticket,
            String streamUrl,
            long expiresInSeconds
    ) {
    }

    public record ThumbnailUploadResponse(
            String assetId,
            String thumbnailUrl,
            String contentType,
            long fileSizeBytes
    ) {
    }
}
