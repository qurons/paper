package com.foliomind.core.network

import com.foliomind.core.network.AskRequest
import com.foliomind.core.network.AskResponse
import com.foliomind.core.network.ConsentStatus
import com.foliomind.core.network.DocumentDto
import com.foliomind.core.network.EntitlementDto
import com.foliomind.core.network.FolioApi
import com.foliomind.core.network.SummaryResponse
import com.foliomind.core.network.TranslationJobDto
import com.foliomind.core.network.TranslationPageDto
import com.foliomind.core.network.SegmentDto
import com.foliomind.core.network.UploadIntentRequest
import com.foliomind.core.network.UploadIntentResponse
import com.foliomind.core.network.UsageDto

/** In-memory fake for ViewModel unit tests. */
open class FakeFolioApi(
    private val documents: List<DocumentDto> = emptyList(),
    private val askResponse: AskResponse = AskResponse(answer = "ok"),
    private val summary: SummaryResponse = SummaryResponse(documentId = "d", summary = "sum"),
    private val listError: Throwable? = null
) : FolioApi {

    var lastAsk: AskRequest? = null
    var summarizeCalledFor: String? = null
    var putUrl: String? = null
    var putSize: Int = 0
    var completeCalledFor: String? = null
    var consent = ConsentStatus()
    var usage = UsageDto(tier = "FREE", aiUsedToday = 3, aiLimitPerDay = 20, translationUnitsThisMonth = 10, translationLimitPerMonth = 50)
    var lastConsent: Pair<String, Boolean>? = null

    override suspend fun listDocuments(limit: Int): List<DocumentDto> {
        listError?.let { throw it }
        return documents
    }

    override suspend fun getDocument(id: String): DocumentDto =
        documents.first { it.id == id }

    override suspend fun createUploadIntent(request: UploadIntentRequest): UploadIntentResponse =
        UploadIntentResponse(documentId = "new-doc", uploadUrl = "https://storage.invalid/put/new-doc")

    override suspend fun putBytes(url: String, bytes: ByteArray, contentType: String) {
        putUrl = url
        putSize = bytes.size
    }

    override suspend fun markUploadComplete(documentId: String): DocumentDto {
        completeCalledFor = documentId
        return DocumentDto(id = documentId, title = "imported", status = "QUEUED")
    }

    override suspend fun ask(request: AskRequest): AskResponse {
        lastAsk = request
        return askResponse
    }

    override suspend fun summarize(documentId: String): SummaryResponse {
        summarizeCalledFor = documentId
        return summary
    }

    override suspend fun getConsent(): ConsentStatus = consent

    override suspend fun setConsent(type: String, granted: Boolean, policyVersion: String) {
        lastConsent = type to granted
        consent = if (type == "AI_PROCESSING") consent.copy(aiProcessing = granted) else consent.copy(translation = granted)
    }

    override suspend fun getUsage(): UsageDto = usage

    private val defaultJob = TranslationJobDto(
        jobId = "tj1", sourceDocumentId = "d", targetLanguage = "ru",
        mode = "LAYOUT_PRESERVING", status = "REVIEW_REQUIRED", progress = 100,
        warnings = listOf("low_ocr_confidence")
    )
    private val defaultPages = listOf(
        TranslationPageDto(
            pageNumber = 1, fidelityStatus = "NEEDS_REVIEW", warnings = listOf("low_ocr_confidence"),
            segments = listOf(SegmentDto(segmentId = "s1", sourceText = "Hello", translatedText = "Privet", reviewStatus = "PENDING"))
        )
    )
    var createTranslationFor: String? = null
    var correctedSegment: Triple<String, String, String>? = null
    var finalizedJobId: String? = null

    override suspend fun createTranslation(documentId: String, targetLanguage: String, mode: String, sourceLanguage: String?): TranslationJobDto {
        createTranslationFor = documentId
        return defaultJob
    }

    override suspend fun getTranslationPages(jobId: String): List<TranslationPageDto> = defaultPages

    override suspend fun correctSegment(jobId: String, segmentId: String, translatedText: String): TranslationJobDto {
        correctedSegment = Triple(jobId, segmentId, translatedText)
        return defaultJob
    }

    override suspend fun finalizeTranslation(jobId: String): TranslationJobDto {
        finalizedJobId = jobId
        return defaultJob.copy(status = "COMPLETED")
    }

    var entitlement = EntitlementDto(tier = "FREE", adFree = false)
    var verifyFor: Pair<String, String>? = null
    var loggedOut = false

    override suspend fun getEntitlements(): EntitlementDto = entitlement

    override suspend fun verifyPurchase(productId: String, purchaseToken: String): EntitlementDto {
        verifyFor = productId to purchaseToken
        entitlement = entitlement.copy(tier = "PRO", adFree = true, status = "ACTIVE")
        return entitlement
    }

    override suspend fun restore(platform: String): EntitlementDto = entitlement

    override suspend fun logout() { loggedOut = true }

    override fun close() {}
}
