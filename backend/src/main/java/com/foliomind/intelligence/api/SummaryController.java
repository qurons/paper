package com.foliomind.intelligence.api;

import com.foliomind.intelligence.application.SummaryService;
import com.foliomind.intelligence.api.dto.SummaryResponse;
import com.foliomind.shared.security.CurrentUserProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Summary endpoint (API spec §2). */
@RestController
@RequestMapping("/api/v1/documents")
public class SummaryController {

    private final SummaryService summaryService;
    private final CurrentUserProvider currentUser;

    public SummaryController(SummaryService summaryService, CurrentUserProvider currentUser) {
        this.summaryService = summaryService;
        this.currentUser = currentUser;
    }

    @PostMapping("/{documentId}/summaries")
    @ResponseStatus(HttpStatus.CREATED)
    public SummaryResponse summarize(@PathVariable UUID documentId) {
        return summaryService.summarize(currentUser.requireUserId(), documentId);
    }
}
