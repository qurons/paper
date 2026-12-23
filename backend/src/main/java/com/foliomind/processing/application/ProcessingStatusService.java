package com.foliomind.processing.application;

import com.foliomind.documents.domain.DocumentStatus;
import com.foliomind.documents.persistence.DocumentEntity;
import com.foliomind.documents.persistence.DocumentPageEntity;
import com.foliomind.documents.persistence.DocumentPageRepository;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.processing.api.ProcessingStatusDto;
import com.foliomind.processing.api.ProcessingStatusDto.PageStatus;
import com.foliomind.shared.error.ApiException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Builds a processing-status snapshot (owner-scoped) used by polling and the SSE stream. */
@Service
public class ProcessingStatusService {

  private final DocumentRepository documentRepository;
  private final DocumentPageRepository pageRepository;

  public ProcessingStatusService(
      DocumentRepository documentRepository, DocumentPageRepository pageRepository) {
    this.documentRepository = documentRepository;
    this.pageRepository = pageRepository;
  }

  @Transactional(readOnly = true)
  public ProcessingStatusDto snapshot(UUID owner, UUID documentId) {
    DocumentEntity doc =
        documentRepository
            .findByIdAndOwnerUserId(documentId, owner)
            .orElseThrow(() -> ApiException.notFound("document"));

    List<PageStatus> pages =
        pageRepository.findByDocumentIdOrderByPageNumberAsc(documentId).stream()
            .map(this::toPageStatus)
            .toList();

    DocumentStatus status = doc.getStatus();
    return new ProcessingStatusDto(
        documentId.toString(), status.name(), progress(status), isTerminal(status), pages);
  }

  private PageStatus toPageStatus(DocumentPageEntity p) {
    Double conf = p.getOcrConfidence() == null ? null : p.getOcrConfidence().doubleValue();
    return new PageStatus(p.getPageNumber(), p.getStatus().name(), conf);
  }

  public static boolean isTerminal(DocumentStatus s) {
    return s == DocumentStatus.READY
        || s == DocumentStatus.DELETED
        || s == DocumentStatus.DELETION_PENDING
        || s == DocumentStatus.UPLOAD_FAILED
        || s == DocumentStatus.VALIDATION_FAILED
        || s == DocumentStatus.PROCESSING_FAILED;
  }

  private int progress(DocumentStatus s) {
    return switch (s) {
      case CREATED -> 5;
      case UPLOAD_PENDING -> 15;
      case UPLOADED -> 25;
      case QUEUED -> 35;
      case PROCESSING -> 60;
      case PARTIALLY_READY -> 85;
      case READY, DELETED, DELETION_PENDING -> 100;
      case UPLOAD_FAILED, VALIDATION_FAILED, PROCESSING_FAILED -> 0;
    };
  }
}
