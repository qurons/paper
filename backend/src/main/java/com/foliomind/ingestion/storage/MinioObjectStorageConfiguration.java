package com.foliomind.ingestion.storage;

import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import io.minio.http.Method;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * MinIO/S3 adapter for {@link ObjectStoragePort}. Active only when
 * {@code foliomind.storage.enabled=true}. Signed URLs are short-lived and object-scoped
 * (docs 13 §4).
 */
@Configuration
@ConditionalOnProperty(name = "foliomind.storage.enabled", havingValue = "true")
public class MinioObjectStorageConfiguration {

    private static final Logger log = LoggerFactory.getLogger(MinioObjectStorageConfiguration.class);

    @Bean
    ObjectStoragePort minioObjectStoragePort(StorageProperties props) {
        MinioClient client = MinioClient.builder()
                .endpoint(props.endpoint())
                .credentials(props.accessKey(), props.secretKey())
                .build();
        log.info("Object storage enabled bucket={}", props.bucket());
        return new ObjectStoragePort() {
            @Override
            public PresignedUrl generateUploadUrl(String objectKey, Duration expiry) {
                String url = presign(Method.PUT, objectKey, expiry);
                return new PresignedUrl(url, Instant.now().plus(expiry));
            }

            @Override
            public PresignedUrl generateDownloadUrl(String objectKey, Duration expiry) {
                String url = presign(Method.GET, objectKey, expiry);
                return new PresignedUrl(url, Instant.now().plus(expiry));
            }

            @Override
            public void delete(String objectKey) {
                try {
                    client.removeObject(RemoveObjectArgs.builder()
                            .bucket(props.bucket())
                            .object(objectKey)
                            .build());
                } catch (Exception e) {
                    // Do not log object contents/keys beyond identity; safe message.
                    throw new RuntimeException("object_delete_failed", e);
                }
            }

            private String presign(Method method, String objectKey, Duration expiry) {
                try {
                    return client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                            .method(method)
                            .bucket(props.bucket())
                            .object(objectKey)
                            .expiry((int) expiry.toSeconds(), TimeUnit.SECONDS)
                            .build());
                } catch (Exception e) {
                    throw new RuntimeException("object_presign_failed", e);
                }
            }
        };
    }
}
