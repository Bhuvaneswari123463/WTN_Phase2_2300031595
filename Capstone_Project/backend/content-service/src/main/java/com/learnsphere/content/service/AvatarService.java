package com.learnsphere.content.service;

import com.learnsphere.content.dto.response.AvatarUploadResponse;
import java.io.InputStream;
import org.springframework.web.multipart.MultipartFile;

public interface AvatarService {

    AvatarUploadResponse uploadAvatar(String userId, MultipartFile file);

    AvatarStream openAvatar(String assetId);

    record AvatarStream(String contentType, long sizeBytes, InputStream stream) {
    }
}
