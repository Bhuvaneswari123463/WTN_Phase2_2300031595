package com.learnsphere.content.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.learnsphere.content.dto.response.AvatarUploadResponse;
import com.learnsphere.content.entity.MaterialAsset;
import com.learnsphere.content.repository.MaterialAssetRepository;
import io.minio.MinioClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AvatarServiceImplTest {

    @Mock private MinioClient minioClient;
    @Mock private MaterialAssetRepository repository;

    private AvatarServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AvatarServiceImpl(minioClient, repository, "learnsphere-materials");
    }

    @Test
    void uploadsValidPngAndReturnsPublicAvatarUrl() throws Exception {
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x01};
        MockMultipartFile file = new MockMultipartFile("file", "my photo.png", "image/png", pngHeader);
        when(repository.save(any(MaterialAsset.class))).thenAnswer(inv -> inv.getArgument(0));

        AvatarUploadResponse res = service.uploadAvatar("user-1", file);

        assertThat(res.avatarUrl()).startsWith("/api/content/public/avatars/");
        assertThat(res.contentType()).isEqualTo("image/png");
        verify(minioClient).putObject(any());
        verify(repository).save(any(MaterialAsset.class));
    }

    @Test
    void rejectsSpoofedNonImagePayload() {
        MockMultipartFile fake = new MockMultipartFile("file", "evil.png", "image/png", "not-a-real-image".getBytes());
        assertThatThrownBy(() -> service.uploadAvatar("user-1", fake))
                .isInstanceOf(ResponseStatusException.class);
    }
}
