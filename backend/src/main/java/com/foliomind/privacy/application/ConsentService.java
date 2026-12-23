package com.foliomind.privacy.application;

import com.foliomind.privacy.persistence.ConsentRecordEntity;
import com.foliomind.privacy.persistence.ConsentRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Explicit consent for server-side AI/translation processing (docs 13 §3, ADR-007). Grant is
 * append-style; revocation stamps {@code revokedAt}. AI endpoints must call {@link #requireActive}
 * before sending content to a provider.
 */
@Service
public class ConsentService {

    public static final String AI_PROCESSING = "AI_PROCESSING";
    public static final String TRANSLATION = "TRANSLATION";

    private final ConsentRecordRepository repository;

    public ConsentService(ConsentRecordRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void grant(UUID userId, String type, String policyVersion, boolean granted) {
        ConsentRecordEntity record = new ConsentRecordEntity();
        record.setUserId(userId);
        record.setConsentType(type);
        record.setPolicyVersion(policyVersion);
        record.setGranted(granted);
        if (!granted) {
            record.setRevokedAt(Instant.now());
        }
        repository.save(record);
    }

    @Transactional(readOnly = true)
    public boolean isActive(UUID userId, String type) {
        return repository.hasActiveConsent(userId, type);
    }

    /** Throws CONSENT_REQUIRED (403) when no active consent exists for the type. */
    @Transactional(readOnly = true)
    public void requireActive(UUID userId, String type) {
        if (!repository.hasActiveConsent(userId, type)) {
            throw new com.foliomind.shared.error.ApiException(
                    com.foliomind.shared.error.ErrorCode.CONSENT_REQUIRED, 403,
                    "Consent '" + type + "' is required before this operation");
        }
    }
}
