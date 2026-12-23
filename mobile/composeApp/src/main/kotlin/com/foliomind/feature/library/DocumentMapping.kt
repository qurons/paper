package com.foliomind.feature.library

import com.foliomind.core.network.DocumentDto

/** Maps a backend document DTO to the UI model. */
fun DocumentDto.toUiModel(): DocumentUiModel = DocumentUiModel(
    id = id,
    title = title,
    fileType = when {
        mimeType.equals("application/pdf", true) -> "PDF"
        mimeType.contains("jpeg", true) || mimeType.contains("jpg", true) -> "JPG"
        mimeType.contains("png", true) -> "PNG"
        else -> originalFileName.substringAfterLast('.', "").uppercase().take(3).ifEmpty { "DOC" }
    },
    pageCount = 0, // page count comes from document detail / pages endpoint in a later step
    modifiedLabel = (updatedAt ?: createdAt)?.substringBefore('T') ?: "—",
    status = when (status) {
        "READY" -> ProcessingStatus.READY
        "PARTIALLY_READY" -> ProcessingStatus.NEEDS_REVIEW
        "UPLOAD_FAILED", "VALIDATION_FAILED", "PROCESSING_FAILED" -> ProcessingStatus.FAILED
        "CREATED", "UPLOAD_PENDING", "UPLOADED", "QUEUED", "PROCESSING" -> ProcessingStatus.PROCESSING
        else -> ProcessingStatus.READY
    }
)
