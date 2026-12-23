package com.foliomind.privacy.application;

import com.foliomind.billing.persistence.SubscriptionEntitlementEntity;
import com.foliomind.billing.persistence.SubscriptionEntitlementRepository;
import com.foliomind.documents.domain.DocumentStatus;
import com.foliomind.documents.persistence.DocumentEntity;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.processing.application.JobScheduler;
import com.foliomind.processing.application.OutboxService;
import com.foliomind.processing.domain.JobType;
import com.foliomind.profile.persistence.UserPreferenceEntity;
import com.foliomind.profile.persistence.UserPreferenceRepository;
import com.foliomind.reminders.persistence.ReminderEntity;
import com.foliomind.reminders.persistence.ReminderRepository;
import com.foliomind.shared.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Export and account-deletion workflows (docs 13 §7, FR-012). Export returns the user's own
 * metadata (never another tenant's). Deletion marks the account, transitions documents to
 * DELETION_PENDING and enqueues per-document delete jobs (object + derived + index removal).
 */
@Service
public class PrivacyService {

    private final AppUserRepository userRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final DocumentRepository documentRepository;
    private final ReminderRepository reminderRepository;
    private final SubscriptionEntitlementRepository entitlementRepository;
    private final JobScheduler jobScheduler;
    private final OutboxService outboxService;

    public PrivacyService(AppUserRepository userRepository,
                          UserPreferenceRepository preferenceRepository,
                          DocumentRepository documentRepository,
                          ReminderRepository reminderRepository,
                          SubscriptionEntitlementRepository entitlementRepository,
                          JobScheduler jobScheduler,
                          OutboxService outboxService) {
        this.userRepository = userRepository;
        this.preferenceRepository = preferenceRepository;
        this.documentRepository = documentRepository;
        this.reminderRepository = reminderRepository;
        this.entitlementRepository = entitlementRepository;
        this.jobScheduler = jobScheduler;
        this.outboxService = outboxService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> export(UUID owner) {
        AppUserEntity user = userRepository.findById(owner)
                .orElseThrow(() -> ApiException.notFound("user"));
        UserPreferenceEntity pref = preferenceRepository.findById(owner).orElse(null);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("userId", user.getId().toString());
        out.put("status", user.getStatus());
        out.put("locale", pref == null ? "en" : pref.getLocale());
        out.put("timezone", pref == null ? null : pref.getTimezone());
        out.put("documents", documentRepository.findByOwnerUserId(owner).stream()
                .map(this::documentView).toList());
        out.put("reminders", reminderRepository.findByOwnerUserIdOrderByDueAtAsc(owner).stream()
                .map(this::reminderView).toList());
        out.put("entitlements", entitlementRepository.findByOwnerUserId(owner).stream()
                .map(this::entitlementView).toList());
        return out;
    }

    @Transactional
    public Map<String, Object> requestAccountDeletion(UUID owner) {
        AppUserEntity user = userRepository.findById(owner)
                .orElseThrow(() -> ApiException.notFound("user"));
        user.setStatus("DELETED");
        userRepository.save(user);

        List<DocumentEntity> docs = documentRepository.findByOwnerUserId(owner);
        for (DocumentEntity doc : docs) {
            if (doc.getStatus() == DocumentStatus.DELETED) {
                continue;
            }
            if (doc.getStatus().canTransitionTo(DocumentStatus.DELETION_PENDING)) {
                doc.transitionTo(DocumentStatus.DELETION_PENDING);
                doc.setDeletedAt(Instant.now());
                documentRepository.save(doc);
                jobScheduler.enqueue(doc.getId(), JobType.DELETE, "delete-" + doc.getId(), null);
            }
        }
        outboxService.append("account", owner, "AccountDeletionRequested", "{}");

        return Map.of(
                "status", "DELETION_PENDING",
                "documentsQueued", docs.stream()
                        .filter(d -> d.getStatus() == DocumentStatus.DELETION_PENDING).count(),
                "message", "Account and documents scheduled for deletion");
    }

    private Map<String, Object> documentView(DocumentEntity d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId().toString());
        m.put("title", d.getTitle());
        m.put("originalFileName", d.getOriginalFileName());
        m.put("mimeType", d.getMimeType());
        m.put("sizeBytes", d.getSizeBytes());
        m.put("status", d.getStatus().name());
        m.put("category", d.getCategory() == null ? null : d.getCategory().name());
        m.put("createdAt", d.getCreatedAt().toString());
        return m;
    }

    private Map<String, Object> reminderView(ReminderEntity r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId().toString());
        m.put("title", r.getTitle());
        m.put("dueAt", r.getDueAt().toString());
        m.put("status", r.getStatus());
        m.put("documentId", r.getDocumentId() == null ? null : r.getDocumentId().toString());
        return m;
    }

    private Map<String, Object> entitlementView(SubscriptionEntitlementEntity e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tier", e.getTier());
        m.put("status", e.getStatus());
        m.put("validUntil", e.getValidUntil() == null ? null : e.getValidUntil().toString());
        return m;
    }
}
