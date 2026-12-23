package com.foliomind.processing.api;

import java.util.List;

/** Snapshot of a document's processing state (docs 07 §4 processing progress, API spec §2). */
public record ProcessingStatusDto(
    String documentId, String status, int progress, boolean terminal, List<PageStatus> pages) {

  public record PageStatus(int pageNumber, String status, Double ocrConfidence) {}
}
