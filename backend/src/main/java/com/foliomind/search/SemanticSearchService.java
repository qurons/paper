package com.foliomind.search;

import com.foliomind.documents.persistence.DocumentChunkRepository;
import com.foliomind.intelligence.EmbeddingProviderPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Semantic (vector) search: embed the query and return nearest chunks by cosine distance. */
@Service
public class SemanticSearchService {

    private final DocumentChunkRepository chunkRepository;
    private final EmbeddingProviderPort embeddings;

    public SemanticSearchService(DocumentChunkRepository chunkRepository, EmbeddingProviderPort embeddings) {
        this.chunkRepository = chunkRepository;
        this.embeddings = embeddings;
    }

    @Transactional(readOnly = true)
    public List<VectorHit> search(UUID owner, String query, int limit) {
        double[] vec = embeddings.embed(List.of(query)).get(0);
        return chunkRepository.findNearest(owner, VectorUtils.toLiteral(vec), limit <= 0 ? 10 : limit);
    }
}
