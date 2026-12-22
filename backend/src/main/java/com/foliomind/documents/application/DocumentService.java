package com.foliomind.documents.application;

import com.foliomind.documents.api.dto.DocumentDto;
import com.foliomind.documents.api.dto.UpdateDocumentRequest;
import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.api.dto.UploadIntentResponse;
import com.foliomind.documents.domain.DocumentStatus;
import com.foliomind.documents.persistence.DocumentEntity;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.ingestion.FilePolicy;
import com.foliomind.ingestion.storage.ObjectStoragePort;
import com.foliomind.processing.domain.JobType;
import com.foliomind.processing.application.JobScheduler;
import com.foliomind.shared.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Document lifecycle application service. Enforces owner scoping, the processing state machine,
 * file policy, and immutable originals. Upload uses short-lived, object-scoped presigned URLs.
 */
@Service
public class DocumentService {

    private static final Duration UPLOAD_URL_TTL = Duration.ofMinutes(15);
    private static final Duration DOWNLOAD_URL_TTL = Duration.ofMinutes(5);

    private final DocumentRepository documentRepository;
    private final ObjectStoragePort objectStorage;
    private final FilePolicy filePolicy;
    private final JobScheduler jobScheduler;

    public DocumentService(DocumentRepository documentRepository,
                           ObjectStoragePort objectStorage,
                           FilePolicy filePolicy,
                           JobScheduler jobScheduler) {
        this.documentRepository = documentRepository;
        this.objectStorage = objectStorage;
        this.filePolicy = filePolicy;
        this.jobScheduler = jobScheduler;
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
        return DocumentDto.from(doc);
    }

    @Transactional(readOnly = true)
    public List<DocumentDto> list(UUID owner, int limit) {
        return documentRepository.findRecentByOwner(owner,
                        org.springframework.data.domain.PageRequest.of(0, clampLimit(limit)))
                .stream().map(DocumentDto::from).toList();
    }

    @Transactional(readOnly = true)
    public DocumentDto get(UUID owner, UUID documentId) {
        return DocumentDto.from(requireOwned(owner, documentId));
    }

    @Transactional
    public DocumentDto update(UUID owner, UUID documentId, UpdateDocumentRequest req) {
        DocumentEntity doc = requireOwned(owner, documentId);
        doc.setTitle(req.title());
        return DocumentDto.from(documentRepository.save(doc));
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

    private int clampLimit(int limit) {
        if (limit <= 0) return 50;
        return Math.min(limit, 200);
    }

    /** Helper used by workers/tests to compute an object key for a document. */
    public static String objectKeyFor(UUID owner, UUID documentId) {
        return "documents/" + owner + "/" + documentId + "/original";
    }
}
