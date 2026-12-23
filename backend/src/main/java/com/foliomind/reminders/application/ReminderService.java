package com.foliomind.reminders.application;

import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.reminders.api.dto.CreateReminderRequest;
import com.foliomind.reminders.api.dto.ReminderDto;
import com.foliomind.reminders.persistence.ReminderEntity;
import com.foliomind.reminders.persistence.ReminderRepository;
import com.foliomind.shared.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Reminder service (docs 04 FR-010). A reminder linked to an extracted document date must be
 * explicitly user-confirmed before creation. All access is owner-scoped.
 */
@Service
public class ReminderService {

    private static final Set<String> STATUSES = Set.of("SCHEDULED", "COMPLETED", "CANCELLED");

    private final ReminderRepository reminderRepository;
    private final DocumentRepository documentRepository;

    public ReminderService(ReminderRepository reminderRepository, DocumentRepository documentRepository) {
        this.reminderRepository = reminderRepository;
        this.documentRepository = documentRepository;
    }

    @Transactional
    public ReminderDto create(UUID owner, CreateReminderRequest req) {
        if (req.documentId() != null) {
            UUID docId = parseUuid(req.documentId());
            if (documentRepository.findByIdAndOwnerUserId(docId, owner).isEmpty()) {
                throw ApiException.notFound("document");
            }
            if (!req.userConfirmed()) {
                throw ApiException.validation("userConfirmed",
                        "an extracted date must be confirmed by the user before creating a reminder");
            }
        }
        ReminderEntity r = new ReminderEntity();
        r.setOwnerUserId(owner);
        r.setTitle(req.title());
        r.setDueAt(req.dueAt());
        r.setTimezone(req.timezone());
        r.setDocumentId(req.documentId() == null ? null : parseUuid(req.documentId()));
        r.setUserConfirmed(req.userConfirmed());
        r.setStatus("SCHEDULED");
        return ReminderDto.from(reminderRepository.save(r));
    }

    @Transactional(readOnly = true)
    public List<ReminderDto> list(UUID owner) {
        return reminderRepository.findByOwnerUserIdOrderByDueAtAsc(owner).stream()
                .map(ReminderDto::from).toList();
    }

    @Transactional
    public ReminderDto updateStatus(UUID owner, UUID id, String status) {
        if (!STATUSES.contains(status)) {
            throw ApiException.validation("status", "must be one of " + STATUSES);
        }
        ReminderEntity r = reminderRepository.findByIdAndOwnerUserId(id, owner)
                .orElseThrow(() -> ApiException.notFound("reminder"));
        r.setStatus(status);
        return ReminderDto.from(reminderRepository.save(r));
    }

    @Transactional
    public void delete(UUID owner, UUID id) {
        ReminderEntity r = reminderRepository.findByIdAndOwnerUserId(id, owner)
                .orElseThrow(() -> ApiException.notFound("reminder"));
        reminderRepository.delete(r);
    }

    private UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw ApiException.validation("documentId", "invalid uuid");
        }
    }
}
