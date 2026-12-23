package com.foliomind.search;

import java.util.UUID;

/** Projection for a pgvector semantic search hit. */
public interface VectorHit {
    UUID getId();
    UUID getDocumentId();
    Integer getPageNumber();
    String getContent();
    Double getDistance();
}
