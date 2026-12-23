package com.foliomind.processing.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.documents.domain.DocumentStatus;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.processing.domain.JobStatus;
import com.foliomind.processing.domain.JobType;
import com.foliomind.processing.persistence.ProcessingJobEntity;
import com.foliomind.processing.persistence.ProcessingJobRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(
    properties = {
      "foliomind.worker.enabled=true",
      "foliomind.outbox.enabled=true",
      "foliomind.worker.max-attempts=2",
      "foliomind.worker.retry-backoff-ms=0"
    })
@ActiveProfiles("test")
class WorkerAndOutboxTest {

  @Autowired JobWorker worker;
  @Autowired OutboxPublisher outboxPublisher;
  @Autowired OutboxService outboxService;
  @Autowired com.foliomind.processing.persistence.OutboxEventRepository outboxRepo;
  @Autowired JobScheduler jobScheduler;
  @Autowired ProcessingJobRepository jobRepository;
  @Autowired DocumentService documentService;
  @Autowired DocumentProcessingService processingService;
  @Autowired AppUserRepository userRepository;

  private UUID newOwner() {
    AppUserEntity u = new AppUserEntity();
    u.setIdentitySubject("wkr-" + UUID.randomUUID());
    return userRepository.save(u).getId();
  }

  private UUID queuedDocument(UUID owner) {
    var intent =
        documentService.createUploadIntent(
            owner, new UploadIntentRequest("d.pdf", "application/pdf", 1024L, null));
    UUID id = UUID.fromString(intent.documentId());
    documentService.markUploadComplete(owner, id); // QUEUED + enqueues an OCR job
    return id;
  }

  @Test
  void workerProcessesQueuedOcrJob() {
    UUID owner = newOwner();
    UUID docId = queuedDocument(owner);

    worker.poll();

    assertThat(documentService.get(owner, docId).status()).isEqualTo(DocumentStatus.READY.name());
    assertThat(jobRepository.findByDocumentIdAndJobType(docId, JobType.OCR)).isNotEmpty();
    assertThat(
            jobRepository.findByDocumentIdAndJobType(docId, JobType.OCR).stream()
                .allMatch(j -> j.getStatus() == JobStatus.SUCCEEDED))
        .isTrue();
  }

  @Test
  void workerRetriesThenDeadLetters() {
    UUID owner = newOwner();
    UUID docId = queuedDocument(owner);
    worker.poll(); // process → READY (first OCR job SUCCEEDED)

    // Enqueue another OCR job for an already-READY document → handler throws (not QUEUED).
    UUID jobId = jobScheduler.enqueue(docId, JobType.OCR, "retry-" + docId, null);

    worker.poll(); // attempt 1 fails → PENDING (backoff 0)
    assertThat(jobRepository.findById(jobId).orElseThrow().getStatus())
        .isEqualTo(JobStatus.PENDING);

    worker.poll(); // attempt 2 fails → DEAD_LETTERED (max-attempts=2)
    ProcessingJobEntity dead = jobRepository.findById(jobId).orElseThrow();
    assertThat(dead.getStatus()).isEqualTo(JobStatus.DEAD_LETTERED);
    assertThat(dead.getAttempts()).isEqualTo(2);
    assertThat(dead.getLastErrorCode()).isNotBlank();
  }

  @Test
  void outboxPublisherMarksEventsPublished() {
    UUID docId = UUID.randomUUID();
    outboxService.append("document", docId, "TestEvent", "{}");
    assertThat(outboxRepo.findUnpublished()).isNotEmpty();

    outboxPublisher.publish();

    assertThat(outboxRepo.findUnpublished()).isEmpty();
  }
}
