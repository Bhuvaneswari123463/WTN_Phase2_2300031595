package com.learnsphere.certificate.service;

import com.learnsphere.certificate.entity.Certificate;
import com.learnsphere.certificate.exception.CertificateException;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CertificateStorageService {

    private static final Logger log = LoggerFactory.getLogger(CertificateStorageService.class);

    private final MinioClient minioClient;
    private final String bucket;

    public CertificateStorageService(
            MinioClient minioClient,
            @Value("${learnsphere.minio.bucket:learnsphere-certificates}") String bucket) {
        this.minioClient = minioClient;
        this.bucket = bucket;
    }

    public String getBucket() { return bucket; }

    public void storePdf(String objectKey, byte[] pdfBytes) {
        ensureBucket();
        try (InputStream is = new ByteArrayInputStream(pdfBytes)) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(is, pdfBytes.length, -1)
                    .contentType("application/pdf")
                    .build());
        } catch (Exception ex) {
            log.error("Failed to store certificate PDF in MinIO key={}", objectKey, ex);
            throw new CertificateException(HttpStatus.BAD_GATEWAY, "STORAGE_UPLOAD_FAILED",
                    "Unable to store certificate PDF right now");
        }
    }

    public InputStream openPdf(Certificate cert) {
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(cert.getStorageBucket())
                    .object(cert.getStorageKey())
                    .build());
        } catch (Exception ex) {
            log.error("Failed to retrieve certificate PDF from MinIO key={}", cert.getStorageKey(), ex);
            throw new CertificateException(HttpStatus.BAD_GATEWAY, "STORAGE_READ_FAILED",
                    "Unable to retrieve certificate PDF");
        }
    }

    public void deleteQuietly(String objectKey) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
        } catch (Exception ex) {
            log.warn("Failed to clean up certificate PDF key={}: {}", objectKey, ex.getMessage());
        }
    }

    private void ensureBucket() {
        try {
            if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (Exception ex) {
            log.warn("Bucket check failed for {}: {}", bucket, ex.getMessage());
        }
    }
}
