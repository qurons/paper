package com.foliomind.search.api.dto;

/** A document-level search hit with match provenance. */
public record SearchHit(
        String documentId,
        String title,
        String matchType,   // title | content
        Integer pageNumber,  // set for content matches
        String snippet
) {
}
