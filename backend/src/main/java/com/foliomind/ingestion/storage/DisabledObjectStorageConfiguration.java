package com.foliomind.ingestion.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.time.Instant;

/**
 * No-op storage adapter used when storage is disabled (unit/integration tests and bare dev
 * runs without MinIO). Returns placeholder URLs so the API contract can be exercised without
 * a live object store. NEVER enable in production.
 */
@Configuration
@ConditionalOnProperty(name = "foliomind.storage.enabled", havingValue = "false", matchIfMissing = true)
public class DisabledObjectStorageConfiguration {

    private static final Logger log = LoggerFactory.getLogger(DisabledObjectStorageConfiguration.class);

    @Bean
    ObjectStoragePort disabledObjectStoragePort() {
        log.warn("Object storage DISABLED — returning placeholder URLs. Not for production.");
        return new ObjectStoragePort() {
            @Override
            public PresignedUrl generateUploadUrl(String objectKey, Duration expiry) {
                return new PresignedUrl("https://storage.invalid/put/" + objectKey, Instant.now().plus(expiry));
            }

            @Override
            public PresignedUrl generateDownloadUrl(String objectKey, Duration expiry) {
                return new PresignedUrl("https://storage.invalid/get/" + objectKey, Instant.now().plus(expiry));
            }

            @Override
            public void delete(String objectKey) {
                // no-op
            }
        };
    }
}
