package com.foliomind.intelligence.application;

import com.foliomind.documents.persistence.DocumentChunkEntity;
import com.foliomind.documents.persistence.DocumentChunkRepository;
import com.foliomind.intelligence.EmbeddingProviderPort;
import com.foliomind.search.VectorUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Generates embeddings for a document's chunks and stores them in the pgvector column (docs 09 §3).
 * Runs only on Postgres; the embedding provider is a replaceable port.
 */
@Service
public class EmbeddingIndexService {

    private final DocumentChunkRepository chunkRepository;
    private final EmbeddingProviderPort embeddings;

    public EmbeddingIndexService(DocumentChunkRepository chunkRepository, EmbeddingProviderPort embeddings) {
        this.chunkRepository = chunkRepository;
        this.embeddings = embeddings;
    }

    @Transactional
    public int index(UUID documentId) {
        List<DocumentChunkEntity> chunks = chunkRepository.findByDocumentId(documentId);
        if (chunks.isEmpty()) {
            return 0;
        }
        List<String> texts = chunks.stream().map(DocumentChunkEntity::getContent).toList();
        List<double[]> vectors = embeddings.embed(texts);
        int count = 0;
        for (int i = 0; i < chunks.size(); i++) {
            chunkRepository.setEmbedding(chunks.get(i).getId(), VectorUtils.toLiteral(vectors.get(i)));
            count++;
        }
        return count;
    }
}
