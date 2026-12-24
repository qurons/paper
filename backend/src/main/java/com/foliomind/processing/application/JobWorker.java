package com.foliomind.processing.application;

import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.ingestion.storage.ObjectStoragePort;
import com.foliomind.processing.domain.JobStatus;
import com.foliomind.processing.persistence.ProcessingJobEntity;
import com.foliomind.processing.persistence.ProcessingJobRepository;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Durable job worker (docs 08 §4). Atomically claims jobs (Postgres {@code FOR UPDATE SKIP LOCKED}
 * when {@code foliomind.worker.atomic-claim=true}, portable otherwise), dispatches by type, and
 * applies bounded exponential backoff with dead-lettering. The claim transaction commits before the
 * (slow) handler runs, so row locks are not held across external calls. Disabled by default; enable
 * with {@code foliomind.worker.enabled=true}.
 */
@Component
@ConditionalOnProperty(name = "foliomind.worker.enabled", havingValue = "true")
public class JobWorker {

  private static final Logger log = LoggerFactory.getLogger(JobWorker.class);

  private final JobClaimService claimService;
  private final ProcessingJobRepository jobRepository;
  private final DocumentProcessingService processingService;
  private final ObjectStoragePort storage;
  private final boolean atomicClaim;
  private final int maxAttempts;
  private final long retryBackoffMs;

  public JobWorker(
      JobClaimService claimService,
      ProcessingJobRepository jobRepository,
      DocumentProcessingService processingService,
      ObjectStoragePort storage,
      @Value("${foliomind.worker.atomic-claim:false}") boolean atomicClaim,
      @Value("${foliomind.worker.max-attempts:4}") int maxAttempts,
      @Value("${foliomind.worker.retry-backoff-ms:1000}") long retryBackoffMs) {
    this.claimService = claimService;
    this.jobRepository = jobRepository;
    this.processingService = processingService;
    this.storage = storage;
    this.atomicClaim = atomicClaim;
    this.maxAttempts = maxAttempts;
    this.retryBackoffMs = retryBackoffMs;
  }

  @Scheduled(fixedDelayString = "${foliomind.worker.poll-interval-ms:5000}")
  public void poll() {
    Instant now = Instant.now();
    claimService.reclaimExpired(now, maxAttempts);
    List<ProcessingJobEntity> jobs = claimService.claim(atomicClaim, now);
    for (ProcessingJobEntity job : jobs) {
      try {
        dispatch(job);
        markSucceeded(job);
      } catch (Exception e) {
        handleFailure(job, e);
      }
    }
  }

  void dispatch(ProcessingJobEntity job) {
    switch (job.getJobType()) {
      case OCR -> processingService.processQueuedDocument(job.getDocumentId());
      case DELETE -> {
        if (job.getDocumentId() != null) {
          storage.delete("documents/" + job.getDocumentId() + "/original");
        }
      }
      default -> log.info("no-op handler for jobType={}", job.getJobType());
    }
  }

  private void markSucceeded(ProcessingJobEntity job) {
    job.setStatus(JobStatus.SUCCEEDED);
    job.setLockedUntil(null);
    jobRepository.save(job);
  }

  void handleFailure(ProcessingJobEntity job, Exception e) {
    String code = e.getClass().getSimpleName();
    if (job.getAttempts() >= maxAttempts) {
      job.setStatus(JobStatus.DEAD_LETTERED);
      job.setLastErrorCode(code);
      log.warn("job dead-lettered jobId={} attempts={}", job.getId(), job.getAttempts());
    } else {
      long backoff = (long) (Math.pow(2, job.getAttempts()) * retryBackoffMs);
      job.setStatus(JobStatus.PENDING);
      job.setAvailableAt(Instant.now().plusMillis(backoff));
      job.setLastErrorCode(code);
    }
    job.setLockedUntil(null);
    jobRepository.save(job);
  }
}
