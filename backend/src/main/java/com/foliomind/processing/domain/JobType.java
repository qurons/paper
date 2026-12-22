package com.foliomind.processing.domain;

/** Kinds of asynchronous work (docs 08 §4, 10 §2). */
public enum JobType {
    VALIDATE,
    OCR,
    EMBED,
    SUMMARIZE,
    EXTRACT,
    TRANSLATE,
    EXPORT,
    DELETE
}
