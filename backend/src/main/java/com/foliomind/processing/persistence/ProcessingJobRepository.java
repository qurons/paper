package com.foliomind.processing.persistence;

import com.foliomind.processing.domain.JobStatus;
import com.foliomind.processing.domain.JobType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcessingJobRepository extends JpaRepository<ProcessingJobEntity, UUID> {

  List<ProcessingJobEntity> findByDocumentIdAndJobType(UUID documentId, JobType jobType);

  /**
   * Candidate jobs ready to run. Actual lease acquisition should use {@code SELECT ... FOR UPDATE
   * SKIP LOCKED} in a native query for horizontal worker safety; the foundation keeps this portable
   * and the worker service sets {@code lockedUntil}.
   */
  @Query(
      """
            select j from ProcessingJobEntity j
             where j.status = :status
               and j.availableAt <= :now
             order by j.availableAt asc
            """)
  List<ProcessingJobEntity> findClaimable(
      @Param("status") JobStatus status, @Param("now") Instant now, Pageable pageable);

  @Query(
      """
            select j from ProcessingJobEntity j
             where j.status = com.foliomind.processing.domain.JobStatus.RUNNING
               and j.lockedUntil <= :now
            """)
  List<ProcessingJobEntity> findExpiredLeases(@Param("now") Instant now);

  /**
   * Atomic lease acquisition for horizontal workers: locks the next claimable rows and skips any
   * already locked by another worker (Postgres only; used when {@code
   * foliomind.worker.atomic-claim} is enabled). Call inside a transaction that then marks the rows
   * RUNNING.
   */
  @Query(
      value =
          """
              select * from processing_job
               where status = 'PENDING'
                 and available_at <= cast(:now as timestamptz)
               order by available_at asc
               limit :batch
               for update skip locked
              """,
      nativeQuery = true)
  List<ProcessingJobEntity> findClaimableForUpdate(
      @Param("now") Instant now, @Param("batch") int batch);
}
