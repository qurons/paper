package com.foliomind.processing.application;

import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.ingestion.storage.ObjectStoragePort;
import com.foliomind.processing.domain.JobStatus;
import com.foliomind.processing.persistence.ProcessingJobEntity;
import com.foliomind.processing.persistence.ProcessingJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Durable job worker (docs 08 §4). Polls claimable jobs, leases them, dispatches by type, and
 * applies bounded exponential backoff with dead-lettering. Disabled by default; enable with
 * {@code foliomind.worker.enabled=true}. In production each job type is idempotent and the claim
 * uses {@code SELECT ... FOR UPDATE SKIP LOCKED}.
 */
@Component
@ConditionalOnProperty(name = "foliomind.worker.enabled", havingValue = "true")
public class JobWorker {

    private static final Logger log = LoggerFactory.getLogger(JobWorker.class);
    private static final int MAX_ATTEMPTS = 4;
    private static final int BATCH = 10;
    private static final long LEASE_SECONDS = 120;

    private final ProcessingJobRepository jobRepository;
    private final DocumentProcessingService processingService;
    private final ObjectStoragePort storage;

    public JobWorker(ProcessingJobRepository jobRepository,
                     DocumentProcessingService processingService,
                     ObjectStoragePort storage) {
        this.jobRepository = jobRepository;
        this.processingService = processingService;
        this.storage = storage;
    }

    @Scheduled(fixedDelayString = "${foliomind.worker.poll-interval-ms:5000}")
    public void poll() {
        List<ProcessingJobEntity> jobs =
                jobRepository.findClaimable(JobStatus.PENDING, Instant.now(), PageRequest.of(0, BATCH));
        for (ProcessingJobEntity job : jobs) {
            try {
                run(job);
            } catch (Exception e) {
                handleFailure(job, e);
            }
        }
    }

    @Transactional
    protected void run(ProcessingJobEntity job) {
        job.setStatus(JobStatus.RUNNING);
        job.setLockedUntil(Instant.now().plusSeconds(LEASE_SECONDS));
        job.setAttempts(job.getAttempts() + 1);
        jobRepository.save(job);

        switch (job.getJobType()) {
            case OCR -> processingService.processQueuedDocument(job.getDocumentId());
            case DELETE -> {
                if (job.getDocumentId() != null) {
                    storage.delete("documents/" + job.getDocumentId() + "/original");
                }
            }
            default -> log.info("no-op handler for jobType={}", job.getJobType());
        }

        job.setStatus(JobStatus.SUCCEEDED);
        job.setLockedUntil(null);
        jobRepository.save(job);
    }

    private void handleFailure(ProcessingJobEntity job, Exception e) {
        String code = e.getClass().getSimpleName();
        if (job.getAttempts() >= MAX_ATTEMPTS) {
            job.setStatus(JobStatus.DEAD_LETTERED);
            job.setLastErrorCode(code);
            log.warn("job dead-lettered jobId={} attempts={}", job.getId(), job.getAttempts());
        } else {
            long backoff = (long) (Math.pow(2, job.getAttempts()) * 1000L); // bounded exponential
            job.setStatus(JobStatus.PENDING);
            job.setAvailableAt(Instant.now().plusMillis(backoff));
            job.setLastErrorCode(code);
        }
        job.setLockedUntil(null);
        jobRepository.save(job);
    }
}
