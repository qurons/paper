package com.foliomind.ingestion.storage;

import java.time.Duration;

/**
 * Port for object storage (docs 08 §5). Provider-specific models must not leak into the core
 * domain; callers work with opaque object keys and short-lived, scoped presigned URLs.
 */
public interface ObjectStoragePort {

    /** Generate a short-lived presigned PUT URL for uploading a single object. */
    PresignedUrl generateUploadUrl(String objectKey, Duration expiry);

    /** Generate a short-lived presigned GET URL for downloading a single object. */
    PresignedUrl generateDownloadUrl(String objectKey, Duration expiry);

    /** Permanently remove an object version. Idempotent. */
    void delete(String objectKey);

    record PresignedUrl(String url, java.time.Instant expiresAt) {
    }
}
