package com.foliomind.ingestion;

import com.foliomind.shared.error.ApiException;
import com.foliomind.shared.error.ErrorCode;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * File intake validation (docs 03 §5). Limits are configurable and to be validated in beta.
 * Rejects unsupported types and oversized files before any processing.
 */
@ConfigurationProperties(prefix = "foliomind.ingestion")
class FilePolicyProperties {
    private long maxPdfBytes = 50L * 1024 * 1024;
    private long maxImageBytes = 20L * 1024 * 1024;
    private int maxPages = 300;
    private Set<String> allowedContentTypes =
            Set.of("application/pdf", "image/jpeg", "image/png", "image/heic");

    public long getMaxPdfBytes() { return maxPdfBytes; }
    public void setMaxPdfBytes(long v) { this.maxPdfBytes = v; }
    public long getMaxImageBytes() { return maxImageBytes; }
    public void setMaxImageBytes(long v) { this.maxImageBytes = v; }
    public int getMaxPages() { return maxPages; }
    public void setMaxPages(int v) { this.maxPages = v; }
    public Set<String> getAllowedContentTypes() { return allowedContentTypes; }
    public void setAllowedContentTypes(Set<String> v) { this.allowedContentTypes = v; }
}

@Component
public class FilePolicy {

    private final FilePolicyProperties props;

    FilePolicy(FilePolicyProperties props) {
        this.props = props;
    }

    public void validate(String contentType, long sizeBytes) {
        if (contentType == null || !props.getAllowedContentTypes().contains(contentType.toLowerCase())) {
            throw new ApiException(ErrorCode.UNSUPPORTED_FILE, 415,
                    "Unsupported file type. Allowed: " + props.getAllowedContentTypes());
        }
        long limit = "application/pdf".equalsIgnoreCase(contentType)
                ? props.getMaxPdfBytes()
                : props.getMaxImageBytes();
        if (sizeBytes <= 0 || sizeBytes > limit) {
            throw new ApiException(ErrorCode.FILE_TOO_LARGE, 413,
                    "File size out of range (limit " + limit + " bytes)");
        }
    }

    int maxPages() {
        return props.getMaxPages();
    }
}
