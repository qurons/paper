package com.foliomind.search.api;

import com.foliomind.documents.persistence.DocumentPageEntity;
import com.foliomind.documents.persistence.DocumentPageRepository;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.shared.security.CurrentUserProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Search endpoint (API spec §2). Foundation uses portable lexical search; PostgreSQL full-text
 * (and optional vector retrieval) is tracked as a follow-up. Results are always owner-scoped.
 */
@RestController
@RequestMapping("/api/v1/search")
public class SearchController {

    private final DocumentPageRepository pageRepository;
    private final DocumentRepository documentRepository;
    private final CurrentUserProvider currentUser;

    public SearchController(DocumentPageRepository pageRepository,
                            DocumentRepository documentRepository,
                            CurrentUserProvider currentUser) {
        this.pageRepository = pageRepository;
        this.documentRepository = documentRepository;
        this.currentUser = currentUser;
    }

    @GetMapping
    public Map<String, Object> search(@RequestParam String q) {
        UUID owner = currentUser.requireUserId();
        List<Map<String, Object>> hits = pageRepository.searchByText(owner, q).stream()
                .map(p -> toHit(owner, p))
                .limit(50)
                .toList();
        return Map.of("query", q, "results", hits);
    }

    private Map<String, Object> toHit(UUID owner, DocumentPageEntity p) {
        String title = documentRepository.findByIdAndOwnerUserId(p.getDocumentId(), owner)
                .map(d -> d.getTitle())
                .orElse(null);
        return Map.of(
                "documentId", p.getDocumentId().toString(),
                "pageNumber", p.getPageNumber(),
                "title", title == null ? "" : title);
    }
}
