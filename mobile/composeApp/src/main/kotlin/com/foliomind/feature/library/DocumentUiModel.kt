package com.foliomind.feature.library

import com.foliomind.design.FolioColors

/** UI-facing document model for the library (mirrors backend DocumentDto). */
data class DocumentUiModel(
    val id: String,
    val title: String,
    val fileType: String,          // PDF | JPG | PNG ...
    val pageCount: Int,
    val modifiedLabel: String,     // locale-formatted
    val status: ProcessingStatus
)

enum class ProcessingStatus { READY, PROCESSING, NEEDS_REVIEW, FAILED }

/** Maps a processing status to a colour token + label (docs 26 §4.6). Never colour alone. */
object StatusPresentation {
    fun color(status: ProcessingStatus) = when (status) {
        ProcessingStatus.READY -> FolioColors.Success
        ProcessingStatus.PROCESSING -> FolioColors.Info
        ProcessingStatus.NEEDS_REVIEW -> FolioColors.Warning
        ProcessingStatus.FAILED -> FolioColors.Error
    }

    fun label(status: ProcessingStatus) = when (status) {
        ProcessingStatus.READY -> "Ready"
        ProcessingStatus.PROCESSING -> "Processing"
        ProcessingStatus.NEEDS_REVIEW -> "Needs review"
        ProcessingStatus.FAILED -> "Failed"
    }
}
