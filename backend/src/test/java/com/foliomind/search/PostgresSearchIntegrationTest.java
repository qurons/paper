package com.foliomind.search;

import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.intelligence.application.EmbeddingIndexService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies PostgreSQL full-text search (tsvector/GIN) and pgvector semantic search against a real
 * Postgres. Enabled only with {@code -Dfoliomind.postgres.it=true} (e.g. after
 * {@code docker compose up -d postgres}), so the default suite and CI stay green without a DB.
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "foliomind.postgres.it", matches = "true")
class PostgresSearchIntegrationTest {

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:postgresql://localhost:5433/foliomind");
        registry.add("spring.datasource.username", () -> "foliomind");
        registry.add("spring.datasource.password", () -> "foliomind");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    @Autowired AppUserRepository userRepository;
    @Autowired DocumentService documentService;
    @Autowired DocumentProcessingService processingService;
    @Autowired FullTextSearchService fullTextSearch;
    @Autowired EmbeddingIndexService embeddingIndex;
    @Autowired SemanticSearchService semanticSearch;

    @Test
    void postgresFullTextAndVectorSearch() {
        AppUserEntity u = new AppUserEntity();
        u.setIdentitySubject("pg-" + UUID.randomUUID());
        UUID owner = userRepository.save(u).getId();

        var intent = documentService.createUploadIntent(owner,
                new UploadIntentRequest("manual.pdf", "application/pdf", 2048L, null));
        UUID docId = UUID.fromString(intent.documentId());
        documentService.markUploadComplete(owner, docId);
        processingService.processQueuedDocument(docId); // page text: "[mock OCR] page 1 placeholder text"

        // Full-text search (tsvector + GIN).
        assertThat(fullTextSearch.search(owner, "placeholder", 10))
                .anyMatch(h -> h.getDocumentId().equals(docId));

        // Embed chunks then semantic (cosine) search (pgvector).
        assertThat(embeddingIndex.index(docId)).isGreaterThanOrEqualTo(1);
        assertThat(semanticSearch.search(owner, "placeholder text", 5))
                .anyMatch(h -> h.getDocumentId().equals(docId));
    }
}
