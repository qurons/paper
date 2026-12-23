package com.foliomind.search.application;

import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.documents.persistence.DocumentPageEntity;
import com.foliomind.documents.persistence.DocumentPageRepository;
import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.search.api.dto.SearchHit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class SearchServiceTest {

    @Autowired AppUserRepository userRepository;
    @Autowired DocumentService documentService;
    @Autowired DocumentProcessingService processingService;
    @Autowired DocumentPageRepository pageRepository;
    @Autowired SearchService searchService;

    private UUID doc(UUID owner, String title, String text) {
        var intent = documentService.createUploadIntent(owner,
                new UploadIntentRequest(title, "application/pdf", 1024L, null));
        UUID id = UUID.fromString(intent.documentId());
        documentService.markUploadComplete(owner, id);
        processingService.processQueuedDocument(id);
        List<DocumentPageEntity> pages = pageRepository.findByDocumentIdOrderByPageNumberAsc(id);
        pages.get(0).setExtractedText(text);
        pageRepository.save(pages.get(0));
        documentService.update(owner, id, new com.foliomind.documents.api.dto.UpdateDocumentRequest(title, null));
        return id;
    }

    @Test
    void ranksTitleMatchesAboveContentAndIsolatesOwners() {
        AppUserEntity u = new AppUserEntity();
        u.setIdentitySubject("search-" + UUID.randomUUID());
        UUID owner = userRepository.save(u).getId();

        UUID warranty = doc(owner, "Car Warranty", "Check brake fluid level every year.");

        List<SearchHit> byTitle = searchService.search(owner, "Warranty", 50);
        assertThat(byTitle).isNotEmpty();
        assertThat(byTitle.get(0).matchType()).isEqualTo("title");
        assertThat(byTitle.get(0).documentId()).isEqualTo(warranty.toString());

        List<SearchHit> byContent = searchService.search(owner, "brake", 50);
        assertThat(byContent).anyMatch(h -> h.documentId().equals(warranty.toString())
                && h.matchType().equals("content") && h.pageNumber() != null);

        // Another owner must not see this document.
        AppUserEntity other = new AppUserEntity();
        other.setIdentitySubject("search-other-" + UUID.randomUUID());
        UUID bob = userRepository.save(other).getId();
        assertThat(searchService.search(bob, "Warranty", 50)).isEmpty();
    }

    @Test
    void blankQueryReturnsNothing() {
        assertThat(searchService.search(UUID.randomUUID(), "  ", 50)).isEmpty();
    }
}
