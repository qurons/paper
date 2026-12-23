package com.foliomind.search;

import com.foliomind.documents.persistence.DocumentPageRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * PostgreSQL full-text search over stored page text (docs 12 §3). Native query — use when running
 * on Postgres; the portable lexical {@link SearchService} remains the H2/default path.
 */
@Service
public class FullTextSearchService {

    private final DocumentPageRepository pageRepository;

    public FullTextSearchService(DocumentPageRepository pageRepository) {
        this.pageRepository = pageRepository;
    }

    @Transactional(readOnly = true)
    public List<TextSearchHit> search(UUID owner, String query, int limit) {
        return pageRepository.searchFullText(owner, query, PageRequest.of(0, limit <= 0 ? 20 : limit));
    }
}
