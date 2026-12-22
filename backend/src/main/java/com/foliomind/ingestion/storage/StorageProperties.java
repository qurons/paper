package com.foliomind.ingestion.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Object storage configuration (docs 08). Secrets come from the environment / secret manager,
 * never from source control.
 */
@ConfigurationProperties(prefix = "foliomind.storage")
public record StorageProperties(
        boolean enabled,
        String endpoint,
        String accessKey,
        String secretKey,
        String bucket,
        boolean secure
) {
    public StorageProperties {
        if (bucket == null || bucket.isBlank()) {
            bucket = "foliomind-documents";
        }
    }
}
