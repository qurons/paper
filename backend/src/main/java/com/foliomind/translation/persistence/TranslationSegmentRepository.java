package com.foliomind.translation.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TranslationSegmentRepository
    extends JpaRepository<TranslationSegmentEntity, UUID> {

  List<TranslationSegmentEntity> findByTranslationPageId(UUID pageId);

  /** Resolve a segment within a job's ownership scope (never expose foreign segments). */
  @Query(
      """
            select s from TranslationSegmentEntity s, TranslationPageEntity p
             where s.translationPageId = p.id
               and p.translationJobId = :jobId
               and s.id = :segmentId
            """)
  List<TranslationSegmentEntity> findInJob(
      @Param("jobId") UUID jobId, @Param("segmentId") UUID segmentId);
}
