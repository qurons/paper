package com.foliomind.documents.domain;

/**
 * High level document category (docs 09 §2, FR-009). Kept intentionally small for MVP;
 * the classifier may map richer taxonomy values into these buckets.
 */
public enum DocumentCategory {
    IDENTITY,
    FINANCIAL,
    CONTRACT,
    MEDICAL,
    TRAVEL,
    EDUCATION,
    RECEIPT,
    WARRANTY,
    OTHER
}
