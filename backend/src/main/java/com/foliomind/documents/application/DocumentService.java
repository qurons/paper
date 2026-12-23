package com.foliomind.documents.application;

import com.foliomind.documents.api.dto.DocumentDto;
import com.foliomind.documents.api.dto.TagDto;
import com.foliomind.documents.api.dto.UpdateDocumentRequest;
import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.api.dto.UploadIntentResponse;
import com.foliomind.documents.domain.DocumentCategory;
import com.foliomind.documents.domain.DocumentStatus;
import com.foliomind.documents.persistence.DocumentEntity;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.ingestion.FilePolicy;
import com.foliomind.ingestion.storage.ObjectStoragePort;
import com.foliomind.processing.application.JobScheduler;
import com.foliomind.processing.domain.JobType;
import com.foliomind.shared.error.ApiException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Document lifecycle application service. Enforces owner scoping, the processing state machine,
 * file policy, and immutable originals. Supports tags/categories (FR-005) and filtered listing.
 */
@Service
public class DocumentService {

    private static final Duration UPLOAD_URL_TTL = Duration.ofMinutes(15);
    private static final Duration DOWNLOAD_URL_TTL = Duration.ofMinutes(5);

    private final DocumentRepository documentRepository;
    private final ObjectStoragePort objectStorage;
    private final FilePolicy filePolicy;
    private final JobScheduler jobScheduler;
    private final TagService tagService;

    public DocumentService(DocumentRepository documentRepository,
                           ObjectStoragePort objectStorage,
                           FilePolicy filePolicy,
                           JobScheduler jobScheduler,
                           TagService tagService) {
        this.documentRepository = documentRepository;
        this.objectStorage = objectStorage;
        this.filePolicy = filePolicy;
        this.jobScheduler = jobScheduler;
        this.tagService = tagService;
    }

    @Transactional
    public UploadIntentResponse createUploadIntent(UUID owner, UploadIntentRequest req) {
        filePolicy.validate(req.contentType(), req.sizeBytes());

        UUID documentId = UUID.randomUUID();
        String objectKey = "documents/" + owner + "/" + documentId + "/original";

        DocumentEntity doc = DocumentEntity.newCreated(
                owner, req.fileName(), req.fileName(), req.contentType(), req.sizeBytes());
        doc.setId(documentId);
        doc.setObjectKey(objectKey);
        doc.setChecksumSha256(req.sha256());
        doc.transitionTo(DocumentStatus.UPLOAD_PENDING);
        documentRepository.save(doc);

        ObjectStoragePort.PresignedUrl upload = objectStorage.generateUploadUrl(objectKey, UPLOAD_URL_TTL);
        return new UploadIntentResponse(
                documentId.toString(),
                upload.url(),
                upload.expiresAt(),
                Map.of("Content-Type", req.contentType()));
    }

    @Transactional
    public DocumentDto markUploadComplete(UUID owner, UUID documentId) {
        DocumentEntity doc = requireOwned(owner, documentId);
        doc.transitionTo(DocumentStatus.UPLOADED);
        doc.transitionTo(DocumentStatus.QUEUED);
        documentRepository.save(doc);
        jobScheduler.enqueue(documentId, JobType.OCR, "ocr-" + documentId, null);
        return toDto(owner, doc);
    }

    @Transactional(readOnly = true)
    public List<DocumentDto> list(UUID owner, int limit, String tag, String category, Boolean archived) {
        int cap = limit <= 0 ? 50 : Math.min(limit, 200);
        boolean showArchived = Boolean.TRUE.equals(archived);
        List<DocumentEntity> docs;
        if (tag != null && !tag.isBlank()) {
            docs = tagService.documentIdsForTag(owner, tag).stream()
                    .map(id -> documentRepository.findByIdAndOwnerUserId(id, owner))
                    .filter(java.util.Optional::isPresent)
                    .map(java.util.Optional::get)
                    .filter(d -> d.getStatus() != DocumentStatus.DELETED && d.isArchived() == showArchived)
                    .limit(cap)
                    .toList();
        } else if (category != null && !category.isBlank()) {
            docs = documentRepository.findByOwnerAndCategory(owner, parseCategory(category), PageRequest.of(0, cap)).stream()
                    .filter(d -> d.isArchived() == showArchived)
                    .toList();
        } else {
            docs = documentRepository.findVisibleByOwner(owner, showArchived, PageRequest.of(0, cap));
        }
        return docs.stream().map(d -> toDto(owner, d)).toList();
    }

    @Transactional(readOnly = true)
    public DocumentDto get(UUID owner, UUID documentId) {
        return toDto(owner, requireOwned(owner, documentId));
    }

    @Transactional
    public DocumentDto update(UUID owner, UUID documentId, UpdateDocumentRequest req) {
        DocumentEntity doc = requireOwned(owner, documentId);
        doc.setTitle(req.title());
        if (req.category() != null && !req.category().isBlank()) {
            doc.setCategory(parseCategory(req.category()));
        }
        return toDto(owner, documentRepository.save(doc));
    }

    @Transactional
    public DocumentDto archive(UUID owner, UUID documentId, boolean archived) {
        DocumentEntity doc = requireOwned(owner, documentId);
        doc.setArchived(archived);
        return toDto(owner, documentRepository.save(doc));
    }

    @Transactional
    public void requestDeletion(UUID owner, UUID documentId) {
        DocumentEntity doc = requireOwned(owner, documentId);
        doc.transitionTo(DocumentStatus.DELETION_PENDING);
        documentRepository.save(doc);
        jobScheduler.enqueue(documentId, JobType.DELETE, "delete-" + documentId, null);
    }

    @Transactional(readOnly = true)
    public ObjectStoragePort.PresignedUrl downloadUrl(UUID owner, UUID documentId) {
        DocumentEntity doc = requireOwned(owner, documentId);
        return objectStorage.generateDownloadUrl(doc.getObjectKey(), DOWNLOAD_URL_TTL);
    }

    private DocumentEntity requireOwned(UUID owner, UUID documentId) {
        return documentRepository.findByIdAndOwnerUserId(documentId, owner)
                .orElseThrow(() -> ApiException.notFound("document"));
    }

    private DocumentDto toDto(UUID owner, DocumentEntity doc) {
        List<String> tags = tagService.tagsForDocument(owner, doc.getId()).stream()
                .map(TagDto::name).toList();
        return DocumentDto.from(doc, tags);
    }

    private DocumentCategory parseCategory(String value) {
        try {
            return DocumentCategory.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw ApiException.validation("category", "unknown category: " + value);
        }
    }

    /** Helper used by workers/tests to compute an object key for a document. */
    public static String objectKeyFor(UUID owner, UUID documentId) {
        return "documents/" + owner + "/" + documentId + "/original";
    }
}
