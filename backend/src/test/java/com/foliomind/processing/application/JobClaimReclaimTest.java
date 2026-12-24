package com.foliomind.processing.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.foliomind.processing.domain.JobStatus;
import com.foliomind.processing.domain.JobType;
import com.foliomind.processing.persistence.ProcessingJobEntity;
import com.foliomind.processing.persistence.ProcessingJobRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class JobClaimReclaimTest {

  @Autowired JobClaimService claimService;
  @Autowired ProcessingJobRepository jobRepository;

  private ProcessingJobEntity runningJob(int attempts) {
    ProcessingJobEntity job = new ProcessingJobEntity();
    job.setJobType(JobType.OCR);
    job.setStatus(JobStatus.RUNNING);
    job.setAttempts(attempts);
    job.setAvailableAt(Instant.now().minus(1, ChronoUnit.MINUTES));
    job.setLockedUntil(Instant.now().minus(10, ChronoUnit.SECONDS)); // expired lease
    return jobRepository.save(job);
  }

  @Test
  void reclaimsExpiredLeaseUnderBudgetToPending() {
    ProcessingJobEntity job = runningJob(1);

    int reclaimed = claimService.reclaimExpired(Instant.now(), 4);
    assertThat(reclaimed).isGreaterThanOrEqualTo(1);

    ProcessingJobEntity after = jobRepository.findById(job.getId()).orElseThrow();
    assertThat(after.getStatus()).isEqualTo(JobStatus.PENDING);
    assertThat(after.getLockedUntil()).isNull();
    assertThat(after.getLastErrorCode()).isEqualTo("LEASE_EXPIRED");
    assertThat(after.getAttempts()).isEqualTo(1); // attempts preserved for retry budget
  }

  @Test
  void deadLettersExpiredLeaseAtMaxAttempts() {
    ProcessingJobEntity job = runningJob(4);

    claimService.reclaimExpired(Instant.now(), 4);

    ProcessingJobEntity after = jobRepository.findById(job.getId()).orElseThrow();
    assertThat(after.getStatus()).isEqualTo(JobStatus.DEAD_LETTERED);
    assertThat(after.getLastErrorCode()).isEqualTo("LEASE_EXPIRED_MAX");
  }
}
