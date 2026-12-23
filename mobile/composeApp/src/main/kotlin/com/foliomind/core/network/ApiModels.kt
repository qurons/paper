package com.foliomind.core.network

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
