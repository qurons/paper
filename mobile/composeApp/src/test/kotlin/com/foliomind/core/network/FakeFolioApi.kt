package com.foliomind.core.network

import com.foliomind.core.network.AskRequest
import com.foliomind.core.network.AskResponse
import com.foliomind.core.network.ConsentStatus
import com.foliomind.core.network.DocumentDto
import com.foliomind.core.network.FolioApi
import com.foliomind.core.network.SummaryResponse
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

    override fun close() {}
}
