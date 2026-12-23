package com.foliomind.documents.api;

import com.foliomind.documents.api.dto.AddTagRequest;
import com.foliomind.documents.api.dto.DocumentDto;
import com.foliomind.documents.api.dto.TagDto;
import com.foliomind.documents.api.dto.UpdateDocumentRequest;
import com.foliomind.documents.api.dto.UploadIntentRequest;
import com.foliomind.documents.api.dto.UploadIntentResponse;
import com.foliomind.documents.application.DocumentProcessingService;
import com.foliomind.documents.application.DocumentService;
import com.foliomind.documents.application.TagService;
import com.foliomind.processing.api.ProcessingStatusDto;
import com.foliomind.processing.application.ProcessingStatusService;
import com.foliomind.shared.security.CurrentUserProvider;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Document endpoints (API spec §2). All routes require authentication and enforce ownership via the
 * current user id. Never expose raw storage keys.
 */
@RestController
@RequestMapping("/api/v1/documents")
public class DocumentsController {

  private final DocumentService documentService;
  private final TagService tagService;
  private final DocumentProcessingService processingService;
  private final ProcessingStatusService statusService;
  private final CurrentUserProvider currentUser;
  private final ScheduledExecutorService streamExecutor =
      Executors.newSingleThreadScheduledExecutor(
          r -> {
            Thread t = new Thread(r, "processing-stream");
            t.setDaemon(true);
            return t;
          });

  public DocumentsController(
      DocumentService documentService,
      TagService tagService,
      DocumentProcessingService processingService,
      ProcessingStatusService statusService,
      CurrentUserProvider currentUser) {
    this.documentService = documentService;
    this.tagService = tagService;
    this.processingService = processingService;
    this.statusService = statusService;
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
  public List<DocumentDto> list(
      @RequestParam(defaultValue = "50") int limit,
      @RequestParam(required = false) String tag,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) Boolean archived) {
    return documentService.list(currentUser.requireUserId(), limit, tag, category, archived);
  }

  @PatchMapping("/{documentId}/archive")
  public DocumentDto archive(
      @PathVariable UUID documentId, @RequestParam(defaultValue = "true") boolean archived) {
    return documentService.archive(currentUser.requireUserId(), documentId, archived);
  }

  @GetMapping("/{documentId}")
  public DocumentDto get(@PathVariable UUID documentId) {
    return documentService.get(currentUser.requireUserId(), documentId);
  }

  @PatchMapping("/{documentId}")
  public DocumentDto update(
      @PathVariable UUID documentId, @Valid @RequestBody UpdateDocumentRequest request) {
    return documentService.update(currentUser.requireUserId(), documentId, request);
  }

  @DeleteMapping("/{documentId}")
  public ResponseEntity<Void> delete(@PathVariable UUID documentId) {
    documentService.requestDeletion(currentUser.requireUserId(), documentId);
    return ResponseEntity.accepted().build();
  }

  @PostMapping("/{documentId}/reprocess")
  public Map<String, Object> reprocess(@PathVariable UUID documentId) {
    var status = processingService.reprocess(currentUser.requireUserId(), documentId);
    return Map.of("documentId", documentId.toString(), "status", status.name());
  }

  @GetMapping("/{documentId}/download-url")
  public Map<String, Object> downloadUrl(@PathVariable UUID documentId) {
    var url = documentService.downloadUrl(currentUser.requireUserId(), documentId);
    return Map.of("downloadUrl", url.url(), "expiresAt", url.expiresAt().toString());
  }

  @PostMapping("/{documentId}/tags")
  @ResponseStatus(HttpStatus.CREATED)
  public List<TagDto> addTag(
      @PathVariable UUID documentId, @Valid @RequestBody AddTagRequest request) {
    return tagService.addTag(currentUser.requireUserId(), documentId, request.name());
  }

  @GetMapping("/{documentId}/tags")
  public List<TagDto> tags(@PathVariable UUID documentId) {
    return tagService.tagsForDocument(currentUser.requireUserId(), documentId);
  }

  @DeleteMapping("/{documentId}/tags/{tagId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void removeTag(@PathVariable UUID documentId, @PathVariable UUID tagId) {
    tagService.removeTag(currentUser.requireUserId(), documentId, tagId);
  }

  @GetMapping("/{documentId}/processing")
  public ProcessingStatusDto processingStatus(@PathVariable UUID documentId) {
    return statusService.snapshot(currentUser.requireUserId(), documentId);
  }

  @GetMapping("/{documentId}/processing/stream")
  public SseEmitter processingStream(@PathVariable UUID documentId) {
    UUID owner = currentUser.requireUserId();
    SseEmitter emitter = new SseEmitter(TimeUnit.MINUTES.toMillis(2));
    try {
      ProcessingStatusDto snap = statusService.snapshot(owner, documentId);
      emitter.send(SseEmitter.event().name("status").data(snap));
      if (snap.terminal()) {
        emitter.complete();
        return emitter;
      }
      // Non-terminal: poll until terminal or timeout, then complete.
      streamExecutor.scheduleAtFixedRate(
          () -> {
            try {
              ProcessingStatusDto s = statusService.snapshot(owner, documentId);
              emitter.send(SseEmitter.event().name("status").data(s));
              if (s.terminal()) {
                emitter.complete();
              }
            } catch (Exception e) {
              emitter.completeWithError(e);
            }
          },
          1,
          1,
          TimeUnit.SECONDS);
    } catch (Exception e) {
      emitter.completeWithError(e);
    }
    return emitter;
  }
}
