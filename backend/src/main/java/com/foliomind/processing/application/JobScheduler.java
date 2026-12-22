package com.foliomind.processing.application;

import com.foliomind.processing.domain.JobStatus;
import com.foliomind.processing.domain.JobType;
import com.foliomind.processing.persistence.ProcessingJobEntity;
import com.foliomind.processing.persistence.ProcessingJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Enqueues durable processing jobs (docs 08 §4). Job creation is idempotent by
 * {@code idempotencyKey} where provided. A separate worker polls and executes jobs; that
 * scheduler/worker loop is tracked in TASKS.md.
 */
@Service
public class JobScheduler {

    private final ProcessingJobRepository jobRepository;

    public JobScheduler(ProcessingJobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Transactional
    public UUID enqueue(UUID documentId, JobType type, String idempotencyKey, String payload) {
        ProcessingJobEntity job = new ProcessingJobEntity();
        job.setDocumentId(documentId);
        job.setJobType(type);
        job.setStatus(JobStatus.PENDING);
        job.setAttempts(0);
        job.setAvailableAt(Instant.now());
        job.setIdempotencyKey(idempotencyKey);
        job.setPayload(payload);
        return jobRepository.save(job).getId();
    }
}
