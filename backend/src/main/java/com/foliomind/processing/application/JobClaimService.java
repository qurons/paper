package com.foliomind.processing.application;

import com.foliomind.processing.domain.JobStatus;
import com.foliomind.processing.persistence.ProcessingJobEntity;
import com.foliomind.processing.persistence.ProcessingJobRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Claims claimable jobs and marks them RUNNING in a single transaction. The atomic mode uses {@code
 * SELECT ... FOR UPDATE SKIP LOCKED} (Postgres) so concurrent workers get disjoint batches and
 * never double-process a job; the portable mode is the H2/dev fallback.
 */
@Service
public class JobClaimService {

  private static final int BATCH = 10;
  private static final long LEASE_SECONDS = 120;

  private final ProcessingJobRepository jobRepository;

  public JobClaimService(ProcessingJobRepository jobRepository) {
    this.jobRepository = jobRepository;
  }

  @Transactional
  public List<ProcessingJobEntity> claim(boolean atomic, Instant now) {
    List<ProcessingJobEntity> jobs =
        atomic
            ? jobRepository.findClaimableForUpdate(now, BATCH)
            : jobRepository.findClaimable(JobStatus.PENDING, now, PageRequest.of(0, BATCH));

    Instant lease = now.plusSeconds(LEASE_SECONDS);
    for (ProcessingJobEntity job : jobs) {
      job.setStatus(JobStatus.RUNNING);
      job.setAttempts(job.getAttempts() + 1);
      job.setLockedUntil(lease);
    }
    jobRepository.saveAll(jobs);
    return jobs;
  }

  /**
   * Reclaims jobs whose lease expired (a worker crashed mid-processing). Jobs under the attempt
   * budget are requeued to PENDING; those at/over the limit are dead-lettered. Returns the
   * reclaimed count.
   */
  @Transactional
  public int reclaimExpired(Instant now, int maxAttempts) {
    List<ProcessingJobEntity> expired = jobRepository.findExpiredLeases(now);
    for (ProcessingJobEntity job : expired) {
      if (job.getAttempts() >= maxAttempts) {
        job.setStatus(JobStatus.DEAD_LETTERED);
        job.setLastErrorCode("LEASE_EXPIRED_MAX");
      } else {
        job.setStatus(JobStatus.PENDING);
        job.setAvailableAt(now);
        job.setLastErrorCode("LEASE_EXPIRED");
      }
      job.setLockedUntil(null);
    }
    jobRepository.saveAll(expired);
    return expired.size();
  }
}
