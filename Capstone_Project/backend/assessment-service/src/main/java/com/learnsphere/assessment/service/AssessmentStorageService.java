package com.learnsphere.assessment.service;

import com.learnsphere.assessment.entity.AssessmentEnums.FileScope;
import com.learnsphere.assessment.entity.AssessmentFile;
import com.learnsphere.assessment.exception.AssessmentException;
import com.learnsphere.assessment.repository.AssessmentFileRepository;
import com.learnsphere.assessment.util.AssessmentFileValidator;
import com.learnsphere.assessment.util.AssessmentFileValidator.ValidatedFile;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AssessmentStorageService {

    private static final Logger log = LoggerFactory.getLogger(AssessmentStorageService.class);

    private final MinioClient minioClient;
    private final AssessmentFileRepository fileRepository;
    private final String bucket;
    private final long maxBytes;
    private final int maxZipEntries;
    private final long maxZipUncompressedBytes;

    public AssessmentStorageService(
            MinioClient minioClient,
            AssessmentFileRepository fileRepository,
            @Value("${learnsphere.minio.bucket:learnsphere-assessments}") String bucket,
            @Value("${learnsphere.upload.max-bytes:26214400}") long maxBytes,
            @Value("${learnsphere.upload.max-zip-entries:50}") int maxZipEntries,
            @Value("${learnsphere.upload.max-zip-uncompressed-bytes:26214400}") long maxZipUncompressedBytes) {
        this.minioClient = minioClient;
        this.fileRepository = fileRepository;
        this.bucket = bucket;
        this.maxBytes = maxBytes;
        this.maxZipEntries = maxZipEntries;
        this.maxZipUncompressedBytes = maxZipUncompressedBytes;
    }

    public AssessmentFile storeFile(
            MultipartFile file,
            String courseId,
            String ownerId,
            FileScope scope,
            String keyPrefix,
            Set<String> allowedFormatsUpper) {
        ValidatedFile validated = AssessmentFileValidator.validate(
                file, allowedFormatsUpper, maxBytes, maxZipEntries, maxZipUncompressedBytes);
        String fileId = UUID.randomUUID().toString();
        String objectKey = keyPrefix + "/" + fileId + "-" + validated.sanitizedFilename();

        ensureBucket();
        try (InputStream is = new ByteArrayInputStream(validated.bytes())) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(is, validated.sizeBytes(), -1)
                    .contentType(validated.contentType())
                    .build());
        } catch (Exception ex) {
            log.error("Failed to upload assessment file to MinIO key={}", objectKey, ex);
            throw new AssessmentException(HttpStatus.BAD_GATEWAY, "STORAGE_UPLOAD_FAILED",
                    "Unable to store uploaded file right now");
        }

        try {
            AssessmentFile meta = new AssessmentFile();
            meta.setId(fileId);
            meta.setCourseId(courseId);
            meta.setOwnerId(ownerId);
            meta.setFileScope(scope);
            meta.setBucketName(bucket);
            meta.setObjectKey(objectKey);
            meta.setOriginalFilename(validated.sanitizedFilename());
            meta.setContentType(validated.contentType());
            meta.setFileSizeBytes(validated.sizeBytes());
            meta.setChecksumSha256(validated.sha256());
            meta.setCreatedAt(Instant.now());
            return fileRepository.saveAndFlush(meta);
        } catch (RuntimeException ex) {
            deleteObjectQuietly(objectKey);
            throw ex;
        }
    }

    public InputStream openStream(AssessmentFile file) {
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(file.getBucketName())
                    .object(file.getObjectKey())
                    .build());
        } catch (Exception ex) {
            log.error("Failed to read MinIO assessment object key={}", file.getObjectKey(), ex);
            throw new AssessmentException(HttpStatus.BAD_GATEWAY, "STORAGE_READ_FAILED",
                    "Unable to retrieve file from storage");
        }
    }

    public void deleteObjectQuietly(String objectKey) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
        } catch (Exception ex) {
            log.warn("Failed to clean up MinIO assessment object key={}: {}", objectKey, ex.getMessage());
        }
    }

    private void ensureBucket() {
        try {
            if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (Exception ex) {
            log.warn("MinIO bucket check failed for {}: {}", bucket, ex.getMessage());
        }
    }
}
