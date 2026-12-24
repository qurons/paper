package com.foliomind.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** DTOs mirroring the backend /api/v1 contract (see OpenAPI /v3/api-docs). */

@Serializable
data class DocumentDto(
    val id: String,
    val title: String,
    val originalFileName: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0,
    val status: String = "",
    val category: String? = null,
    val tags: List<String> = emptyList(),
    val archived: Boolean = false,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

@Serializable
data class UploadIntentRequest(
    val fileName: String,
    val contentType: String,
    val sizeBytes: Long,
    val sha256: String? = null
)

@Serializable
data class UploadIntentResponse(
    val documentId: String,
    val uploadUrl: String,
    val expiresAt: String? = null,
    val requiredHeaders: Map<String, String> = emptyMap()
)

@Serializable
data class Evidence(
    val documentId: String? = null,
    val page: Int = 0,
    val chunkId: String? = null,
    val quote: String? = null
)

@Serializable
data class AskRequest(
    val documentIds: List<String>,
    val question: String
)

@Serializable
data class AskResponse(
    val answerId: String? = null,
    val answer: String,
    val evidence: List<Evidence> = emptyList(),
    val insufficientEvidence: Boolean = false,
    val limitations: List<String> = emptyList()
)

@Serializable
data class SummaryResponse(
    val summaryId: String? = null,
    val documentId: String,
    val summary: String,
    val evidence: List<Evidence> = emptyList(),
    val insufficientEvidence: Boolean = false
)

@Serializable
data class ConsentStatus(
    @SerialName("AI_PROCESSING") val aiProcessing: Boolean = false,
    @SerialName("TRANSLATION") val translation: Boolean = false
)

@Serializable
data class ConsentRequest(
    val type: String,
    val policyVersion: String,
    val granted: Boolean
)

@Serializable
data class UsageDto(
    val tier: String = "FREE",
    val aiUsedToday: Long = 0,
    val aiLimitPerDay: Int = 0,
    val translationUnitsThisMonth: Long = 0,
    val translationLimitPerMonth: Int = 0
)

@Serializable
data class TranslationJobDto(
    val jobId: String,
    val sourceDocumentId: String,
    val sourceLanguage: String? = null,
    val targetLanguage: String,
    val mode: String,
    val status: String,
    val progress: Int = 0,
    val warnings: List<String> = emptyList()
)

@Serializable
data class SegmentDto(
    val segmentId: String,
    val sourceText: String = "",
    val translatedText: String = "",
    val confidence: Double? = null,
    val reviewStatus: String = "AUTO"
)

@Serializable
data class TranslationPageDto(
    val pageNumber: Int,
    val fidelityStatus: String? = null,
    val warnings: List<String> = emptyList(),
    val segments: List<SegmentDto> = emptyList()
)

@Serializable
data class SegmentCorrectionRequest(val translatedText: String)

@Serializable
data class EntitlementDto(
    val tier: String = "FREE",
    val adFree: Boolean = false,
    val status: String? = null,
    val validUntil: String? = null
)

@Serializable
data class VerifyPurchaseRequest(val productId: String, val purchaseToken: String)

@Serializable
data class SearchHitDto(
    val documentId: String,
    val title: String = "",
    val matchType: String = "content",
    val pageNumber: Int? = null,
    val snippet: String? = ""
)

@Serializable
data class SearchResponseDto(
    val query: String = "",
    val results: List<SearchHitDto> = emptyList()
)

@Serializable
data class ReminderDto(
    val id: String,
    val title: String,
    val dueAt: String,
    val timezone: String? = null,
    val status: String = "SCHEDULED",
    val userConfirmed: Boolean = false,
    val documentId: String? = null
)

@Serializable
data class CreateReminderRequest(
    val title: String,
    val dueAt: String,
    val timezone: String? = null,
    val documentId: String? = null,
    val userConfirmed: Boolean = true
)

@Serializable
data class UpdateReminderRequest(val status: String)

@Serializable
data class TagDto(val id: String, val name: String)

@Serializable
data class AccountDeleteDto(
    val status: String = "DELETION_PENDING",
    val documentsQueued: Long = 0,
    val message: String? = null
)

@Serializable
data class PageStatusDto(
    val pageNumber: Int,
    val status: String = "",
    val ocrConfidence: Double? = null
)

@Serializable
data class ProcessingStatusDto(
    val documentId: String,
    val status: String = "",
    val progress: Int = 0,
    val terminal: Boolean = false,
    val pages: List<PageStatusDto> = emptyList()
)
