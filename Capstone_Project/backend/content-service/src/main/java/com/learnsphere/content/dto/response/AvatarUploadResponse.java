package com.learnsphere.content.dto.response;

public record AvatarUploadResponse(
        String assetId,
        String avatarUrl,
        String contentType,
        long fileSizeBytes
) {
}
