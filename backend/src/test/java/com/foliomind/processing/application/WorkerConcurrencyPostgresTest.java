package com.foliomind.processing.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.documents.domain.DocumentStatus;
import com.foliomind.documents.persistence.DocumentPageRepository;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.processing.domain.JobStatus;
import com.foliomind.processing.domain.JobType;
import com.foliomind.processing.persistence.ProcessingJobRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Verifies atomic job claiming under concurrency: multiple worker threads polling at once must
 * claim disjoint jobs (Postgres {@code FOR UPDATE SKIP LOCKED}) so every job is processed exactly
 * once — no duplicate pages, no lost or double-processed jobs. Runs only against a live Postgres
 * with {@code -Dfoliomind.postgres.it=true} (after {@code docker compose up -d postgres}).
 */
@SpringBootTest(
    properties = {
      "foliomind.worker.enabled=true",
      "foliomind.worker.atomic-claim=true",
      "foliomind.worker.poll-interval-ms=60000",
      "foliomind.worker.max-attempts=5",
      "foliomind.worker.retry-backoff-ms=0"
    })
@EnabledIfSystemProperty(named = "foliomind.postgres.it", matches = "true")
class WorkerConcurrencyPostgresTest {

  private static final int DOCS = 12;
  private static final int THREADS = 3;

  @DynamicPropertySource
  static void datasource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", () -> "jdbc:postgresql://localhost:5433/foliomind");
    registry.add("spring.datasource.username", () -> "foliomind");
    registry.add("spring.datasource.password", () -> "foliomind");
    registry.add("spring.flyway.enabled", () -> "true");
    registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
  }

  @Autowired JobWorker worker;
  @Autowired DocumentService documentService;
  @Autowired AppUserRepository userRepository;
  @Autowired ProcessingJobRepository jobRepository;
  @Autowired DocumentPageRepository pageRepository;

  @Test
  void concurrentWorkersClaimDisjointJobs() throws Exception {
    AppUserEntity u = new AppUserEntity();
    u.setIdentitySubject("conc-" + UUID.randomUUID());
    UUID owner = userRepository.save(u).getId();

    List<UUID> docIds = new ArrayList<>();
    for (int i = 0; i < DOCS; i++) {
      var intent =
          documentService.createUploadIntent(
              owner, new UploadIntentRequest("d" + i + ".pdf", "application/pdf", 1024L, null));
      UUID id = UUID.fromString(intent.documentId());
      documentService.markUploadComplete(owner, id); // QUEUED + one PENDING OCR job
      docIds.add(id);
    }

    List<Thread> threads = new ArrayList<>();
    for (int t = 0; t < THREADS; t++) {
      Thread th =
          new Thread(
              () -> {
                for (int i = 0; i < 60; i++) {
                  worker.poll();
                  try {
                    Thread.sleep(10);
                  } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                  }
                }
              });
      th.start();
      threads.add(th);
    }
    for (Thread th : threads) {
      th.join(30000);
    }

    // Every document reached READY with exactly one page (no duplicate processing) and its job
    // SUCCEEDED.
    for (UUID docId : docIds) {
      assertThat(documentService.get(owner, docId).status()).isEqualTo(DocumentStatus.READY.name());
      assertThat(pageRepository.findByDocumentIdOrderByPageNumberAsc(docId)).hasSize(1);
      assertThat(jobRepository.findByDocumentIdAndJobType(docId, JobType.OCR))
          .allMatch(j -> j.getStatus() == JobStatus.SUCCEEDED);
    }
  }
}
