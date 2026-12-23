package com.foliomind.search.application;

import com.foliomind.documents.persistence.DocumentEntity;
import com.foliomind.documents.persistence.DocumentPageEntity;
import com.foliomind.documents.persistence.DocumentPageRepository;
import com.foliomind.documents.persistence.DocumentRepository;
import com.foliomind.search.api.dto.SearchHit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Library search (FR-006, docs 12 §3). Ranks title matches above content matches and dedupes per
 * document. Owner-scoped. Foundation uses portable lexical search; PostgreSQL full-text/vector is a
 * tracked follow-up (needs Postgres).
 */
@Service
public class SearchService {

  private final DocumentRepository documentRepository;
  private final DocumentPageRepository pageRepository;

  public SearchService(
      DocumentRepository documentRepository, DocumentPageRepository pageRepository) {
    this.documentRepository = documentRepository;
    this.pageRepository = pageRepository;
  }

  @Transactional(readOnly = true)
  public List<SearchHit> search(UUID owner, String query, int limit) {
    if (query == null || query.isBlank()) {
      return List.of();
    }
    int cap = limit <= 0 ? 50 : Math.min(limit, 200);
    Map<UUID, SearchHit> byDocument = new LinkedHashMap<>();

    for (DocumentEntity d :
        documentRepository.searchByTitle(owner, query, PageRequest.of(0, cap))) {
      byDocument.put(
          d.getId(),
          new SearchHit(d.getId().toString(), d.getTitle(), "title", null, d.getTitle()));
    }

    for (DocumentPageEntity p : pageRepository.searchByText(owner, query)) {
      byDocument.computeIfAbsent(
          p.getDocumentId(),
          id -> {
            String title =
                documentRepository
                    .findByIdAndOwnerUserId(id, owner)
                    .map(DocumentEntity::getTitle)
                    .orElse("");
            return new SearchHit(
                id.toString(),
                title,
                "content",
                p.getPageNumber(),
                snippet(p.getExtractedText(), query));
          });
      if (byDocument.size() >= cap) {
        break;
      }
    }
    return new ArrayList<>(byDocument.values());
  }

  private String snippet(String text, String query) {
    if (text == null) return "";
    int idx = text.toLowerCase(Locale.ROOT).indexOf(query.toLowerCase(Locale.ROOT));
    int from = idx < 0 ? 0 : Math.max(0, idx - 40);
    int to = Math.min(text.length(), from + 160);
    return text.substring(from, to).trim();
  }
}
