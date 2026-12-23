package com.foliomind.search;

import java.util.UUID;

/** Projection for a PostgreSQL full-text search hit. */
public interface TextSearchHit {
    UUID getDocumentId();
    Integer getPageNumber();
    Double getRank();
}
