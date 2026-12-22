package com.foliomind.processing.domain;

/** Job lifecycle (docs 08 §4). */
public enum JobStatus {
    PENDING,
    RUNNING,
    SUCCEEDED,
    FAILED,
    DEAD_LETTERED,
    CANCELLED
}
