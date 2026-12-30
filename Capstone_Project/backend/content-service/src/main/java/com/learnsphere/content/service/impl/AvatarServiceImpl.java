package com.learnsphere.content.service.impl;

import com.learnsphere.content.dto.response.AvatarUploadResponse;
import com.learnsphere.content.entity.MaterialAsset;
import com.learnsphere.content.repository.MaterialAssetRepository;
import com.learnsphere.content.service.AvatarService;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AvatarServiceImpl implements AvatarService {

    private static final long MAX_AVATAR_BYTES = 2L * 1024L * 1024L; // 2 MB
    private static final String AVATAR_SCOPE = "USER_AVATAR";
    private static final Map<String, String> ALLOWED_EXTENSIONS = Map.of(
            "image/png", "png",
            "image/jpeg", "jpg",
            "image/webp", "webp"
    );

    private final MinioClient minioClient;
    private final MaterialAssetRepository repository;
    private final String bucket;

    public AvatarServiceImpl(
            MinioClient minioClient,
            MaterialAssetRepository repository,
            @Value("${learnsphere.minio.bucket:learnsphere-materials}") String bucket
    ) {
        this.minioClient = minioClient;
        this.repository = repository;
        this.bucket = bucket;
    }

    @Override
    @Transactional
    public AvatarUploadResponse uploadAvatar(String userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Avatar file is required");
        }
        if (file.getSize() > MAX_AVATAR_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Avatar must not exceed 2 MB");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read uploaded file");
        }

        String detectedType = detectImageType(bytes);
        if (detectedType == null || !ALLOWED_EXTENSIONS.containsKey(detectedType)) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Only valid PNG, JPEG, or WEBP images are allowed");
        }

        String assetId = UUID.randomUUID().toString();
        String safeName = sanitizeFilename(file.getOriginalFilename(), ALLOWED_EXTENSIONS.get(detectedType));
        String storageKey = "avatars/" + userId + "/" + assetId + "-" + safeName;

        try {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(storageKey)
                    .stream(new ByteArrayInputStream(bytes), bytes.length, -1)
                    .contentType(detectedType)
                    .build());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Object storage is currently unavailable");
        }

        Instant now = Instant.now();
        MaterialAsset asset = new MaterialAsset();
        asset.setId(assetId);
        asset.setOwnerId(userId);
        asset.setAssetScope(AVATAR_SCOPE);
        asset.setTitle("Profile Picture");
        asset.setOriginalFilename(safeName);
        asset.setStorageBucket(bucket);
        asset.setStorageKey(storageKey);
        asset.setContentType(detectedType);
        asset.setFileSizeBytes(bytes.length);
        asset.setChecksumSha256(sha256Hex(bytes));
        asset.setPreview(true);
        asset.setDisplayOrder(0);
        asset.setCreatedAt(now);
        asset.setUpdatedAt(now);
        repository.save(asset);

        return new AvatarUploadResponse(assetId, "/api/content/public/avatars/" + assetId, detectedType, bytes.length);
    }

    @Override
    @Transactional(readOnly = true)
    public AvatarStream openAvatar(String assetId) {
        MaterialAsset asset = repository.findByIdAndAssetScope(assetId, AVATAR_SCOPE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Avatar not found"));
        try {
            InputStream stream = minioClient.getObject(GetObjectArgs.builder()
                    .bucket(asset.getStorageBucket())
                    .object(asset.getStorageKey())
                    .build());
            return new AvatarStream(asset.getContentType(), asset.getFileSizeBytes(), stream);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Avatar object not found");
        }
    }

    // Magic-byte inspection ensures spoofed extensions/MIME types are rejected.
    static String detectImageType(byte[] data) {
        if (data.length >= 8
                && (data[0] & 0xFF) == 0x89 && data[1] == 0x50 && data[2] == 0x4E && data[3] == 0x47
                && data[4] == 0x0D && data[5] == 0x0A && data[6] == 0x1A && data[7] == 0x0A) {
            return "image/png";
        }
        if (data.length >= 3
                && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (data.length >= 12
                && data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    private String sanitizeFilename(String original, String fallbackExt) {
        String raw = original == null ? "avatar." + fallbackExt : original.replace('\\', '/');
        int slash = raw.lastIndexOf('/');
        if (slash >= 0) raw = raw.substring(slash + 1);
        String cleaned = raw.replaceAll("[^A-Za-z0-9._-]", "_");
        if (cleaned.isBlank() || cleaned.equals(".") || cleaned.equals("..")) {
            return "avatar." + fallbackExt;
        }
        return cleaned.length() > 100 ? cleaned.substring(cleaned.length() - 100) : cleaned;
    }

    private String sha256Hex(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
