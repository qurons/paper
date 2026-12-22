package com.foliomind.documents.api;

import com.foliomind.documents.api.dto.DocumentDto;
import com.foliomind.documents.api.dto.UpdateDocumentRequest;
import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.api.dto.UploadIntentResponse;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.ingestion.storage.ObjectStoragePort;
import com.foliomind.shared.security.CurrentUserProvider;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Document endpoints (API spec §2). All routes require authentication and enforce ownership
 * via the current user id. Never expose raw storage keys.
 */
@RestController
@RequestMapping("/api/v1/documents")
public class DocumentsController {

    private final DocumentService documentService;
    private final CurrentUserProvider currentUser;

    public DocumentsController(DocumentService documentService, CurrentUserProvider currentUser) {
        this.documentService = documentService;
        this.currentUser = currentUser;
    }

    @PostMapping("/upload-intents")
    @ResponseStatus(HttpStatus.CREATED)
    public UploadIntentResponse uploadIntent(@Valid @RequestBody UploadIntentRequest request) {
        return documentService.createUploadIntent(currentUser.requireUserId(), request);
    }

    @PostMapping("/{documentId}/upload-complete")
    public DocumentDto uploadComplete(@PathVariable UUID documentId) {
        return documentService.markUploadComplete(currentUser.requireUserId(), documentId);
    }

    @GetMapping
    public List<DocumentDto> list(@RequestParam(defaultValue = "50") int limit) {
        return documentService.list(currentUser.requireUserId(), limit);
    }

    @GetMapping("/{documentId}")
    public DocumentDto get(@PathVariable UUID documentId) {
        return documentService.get(currentUser.requireUserId(), documentId);
    }

    @PatchMapping("/{documentId}")
    public DocumentDto update(@PathVariable UUID documentId,
                              @Valid @RequestBody UpdateDocumentRequest request) {
        return documentService.update(currentUser.requireUserId(), documentId, request);
    }

    @DeleteMapping("/{documentId}")
    public ResponseEntity<Void> delete(@PathVariable UUID documentId) {
        documentService.requestDeletion(currentUser.requireUserId(), documentId);
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/{documentId}/download-url")
    public Map<String, Object> downloadUrl(@PathVariable UUID documentId) {
        ObjectStoragePort.PresignedUrl url = documentService.downloadUrl(currentUser.requireUserId(), documentId);
        return Map.of("downloadUrl", url.url(), "expiresAt", url.expiresAt().toString());
    }
}
