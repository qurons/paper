package com.foliomind.extraction.api;

import com.foliomind.extraction.api.dto.ExtractResponse;
import com.foliomind.extraction.application.StructuredExtractionService;
import com.foliomind.shared.security.CurrentUserProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Structured extraction endpoints (API spec §2). */
@RestController
@RequestMapping("/api/v1/documents")
public class ExtractionController {

    private final StructuredExtractionService extractionService;
    private final CurrentUserProvider currentUser;

    public ExtractionController(StructuredExtractionService extractionService, CurrentUserProvider currentUser) {
        this.extractionService = extractionService;
        this.currentUser = currentUser;
    }

    @PostMapping("/{documentId}/extract")
    @ResponseStatus(HttpStatus.CREATED)
    public ExtractResponse extract(@PathVariable UUID documentId) {
        return extractionService.extract(currentUser.requireUserId(), documentId);
    }

    @GetMapping("/{documentId}/entities")
    public ExtractResponse list(@PathVariable UUID documentId) {
        return extractionService.list(currentUser.requireUserId(), documentId);
    }
}
