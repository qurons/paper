package com.foliomind.translation.api;

import com.foliomind.shared.security.CurrentUserProvider;
import com.foliomind.translation.api.dto.CreateTranslationRequest;
import com.foliomind.translation.api.dto.SegmentCorrectionRequest;
import com.foliomind.translation.api.dto.TranslationJobDto;
import com.foliomind.translation.api.dto.TranslationPageDto;
import com.foliomind.translation.application.TranslationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Translation endpoints (docs 25 §8). All require authentication, ownership, and TRANSLATION
 * consent; download URLs are short-lived. Never returns raw storage paths.
 */
@RestController
@RequestMapping("/api/v1")
public class TranslationController {

    private final TranslationService translationService;
    private final CurrentUserProvider currentUser;

    public TranslationController(TranslationService translationService, CurrentUserProvider currentUser) {
        this.translationService = translationService;
        this.currentUser = currentUser;
    }

    @PostMapping("/documents/{documentId}/translations")
    @ResponseStatus(HttpStatus.CREATED)
    public TranslationJobDto create(@PathVariable UUID documentId,
                                    @Valid @RequestBody CreateTranslationRequest request) {
        return translationService.createJob(currentUser.requireUserId(), documentId, request);
    }

    @GetMapping("/translations/{jobId}")
    public TranslationJobDto get(@PathVariable UUID jobId) {
        return translationService.get(currentUser.requireUserId(), jobId);
    }

    @GetMapping("/translations/{jobId}/pages")
    public List<TranslationPageDto> pages(@PathVariable UUID jobId) {
        return translationService.pages(currentUser.requireUserId(), jobId);
    }

    @PatchMapping("/translations/{jobId}/segments/{segmentId}")
    public TranslationJobDto correct(@PathVariable UUID jobId,
                                     @PathVariable UUID segmentId,
                                     @Valid @RequestBody SegmentCorrectionRequest request) {
        return translationService.correctSegment(currentUser.requireUserId(), jobId, segmentId,
                request.translatedText());
    }

    @PostMapping("/translations/{jobId}/finalize")
    public TranslationJobDto finalize(@PathVariable UUID jobId) {
        return translationService.finalizeJob(currentUser.requireUserId(), jobId);
    }

    @GetMapping("/translations/{jobId}/download")
    public Map<String, Object> download(@PathVariable UUID jobId) {
        var url = translationService.download(currentUser.requireUserId(), jobId);
        return Map.of("downloadUrl", url.url(), "expiresAt", url.expiresAt().toString());
    }
}
