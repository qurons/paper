package com.foliomind.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.prepareGet
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.readUTF8Line
import kotlinx.serialization.json.Json

/**
 * Repository contract for the FolioMind backend (/api/v1). Kept as an interface so ViewModels are
 * unit-testable with a fake; [KtorFolioApi] is the real implementation.
 */
interface FolioApi {
    suspend fun listDocuments(limit: Int = 50): List<DocumentDto>
    suspend fun getDocument(id: String): DocumentDto
    suspend fun createUploadIntent(request: UploadIntentRequest): UploadIntentResponse
    suspend fun putBytes(url: String, bytes: ByteArray, contentType: String)
    suspend fun markUploadComplete(documentId: String): DocumentDto
    suspend fun ask(request: AskRequest): AskResponse
    suspend fun summarize(documentId: String): SummaryResponse
    suspend fun getConsent(): ConsentStatus
    suspend fun setConsent(type: String, granted: Boolean, policyVersion: String = "v1")
    suspend fun getUsage(): UsageDto
    suspend fun createTranslation(documentId: String, targetLanguage: String, mode: String, sourceLanguage: String?): TranslationJobDto
    suspend fun getTranslationPages(jobId: String): List<TranslationPageDto>
    suspend fun correctSegment(jobId: String, segmentId: String, translatedText: String): TranslationJobDto
    suspend fun finalizeTranslation(jobId: String): TranslationJobDto
    suspend fun getEntitlements(): EntitlementDto
    suspend fun verifyPurchase(productId: String, purchaseToken: String): EntitlementDto
    suspend fun restore(platform: String = "google"): EntitlementDto
    suspend fun logout()
    suspend fun search(query: String, limit: Int = 50): List<SearchHitDto>
    suspend fun listReminders(): List<ReminderDto>
    suspend fun createReminder(request: CreateReminderRequest): ReminderDto
    suspend fun updateReminder(id: String, status: String): ReminderDto
    suspend fun deleteReminder(id: String)
    suspend fun exportAccount(): kotlinx.serialization.json.JsonObject
    suspend fun deleteAccount(): AccountDeleteDto
    suspend fun listTags(documentId: String): List<TagDto>
    suspend fun addTag(documentId: String, name: String): List<TagDto>
    suspend fun removeTag(documentId: String, tagId: String)
    suspend fun streamProcessing(documentId: String, onStatus: (ProcessingStatusDto) -> Unit)
    fun close()
}

/**
 * Ktor implementation. Bearer token is supplied by [tokenProvider] (real OIDC is a tracked
 * follow-up; a dev token keeps the flow compiling and runnable against a local backend). Base URL
 * defaults to the Android emulator host.
 */
class KtorFolioApi(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val tokenProvider: () -> String = { "dev-token" }
) : FolioApi {

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
                encodeDefaults = true
            })
        }
    }

    private val sseJson = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun auth(path: String) = "$baseUrl/api/v1$path"
    private fun authHeader() = "Bearer ${tokenProvider()}"

    override suspend fun listDocuments(limit: Int): List<DocumentDto> =
        client.get(auth("/documents")) {
            parameter("limit", limit)
            header("Authorization", authHeader())
        }.body()

    override suspend fun getDocument(id: String): DocumentDto =
        client.get(auth("/documents/$id")) { header("Authorization", authHeader()) }.body()

    override suspend fun createUploadIntent(request: UploadIntentRequest): UploadIntentResponse =
        client.post(auth("/documents/upload-intents")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
            setBody(request)
        }.body()

    override suspend fun putBytes(url: String, bytes: ByteArray, contentType: String) {
        // Presigned URL is self-authorizing; no bearer header. Content-Type must match the intent.
        client.put(url) {
            contentType(ContentType.parse(contentType))
            setBody(bytes)
        }
    }

    override suspend fun markUploadComplete(documentId: String): DocumentDto =
        client.post(auth("/documents/$documentId/upload-complete")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
        }.body()

    override suspend fun ask(request: AskRequest): AskResponse =
        client.post(auth("/assistant/answers")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
            setBody(request)
        }.body()

    override suspend fun summarize(documentId: String): SummaryResponse =
        client.post(auth("/documents/$documentId/summaries")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
        }.body()

    override suspend fun getConsent(): ConsentStatus =
        client.get(auth("/me/consent")) { header("Authorization", authHeader()) }.body()

    override suspend fun setConsent(type: String, granted: Boolean, policyVersion: String) {
        client.post(auth("/me/consent")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
            setBody(ConsentRequest(type, policyVersion, granted))
        }
    }

    override suspend fun getUsage(): UsageDto =
        client.get(auth("/me/usage")) { header("Authorization", authHeader()) }.body()

    override suspend fun createTranslation(
        documentId: String, targetLanguage: String, mode: String, sourceLanguage: String?
    ): TranslationJobDto =
        client.post(auth("/documents/$documentId/translations")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
            setBody(kotlinx.serialization.json.buildJsonObject {
                put("targetLanguage", kotlinx.serialization.json.JsonPrimitive(targetLanguage))
                put("mode", kotlinx.serialization.json.JsonPrimitive(mode))
                if (sourceLanguage != null) put("sourceLanguage", kotlinx.serialization.json.JsonPrimitive(sourceLanguage))
            })
        }.body()

    override suspend fun getTranslationPages(jobId: String): List<TranslationPageDto> =
        client.get(auth("/translations/$jobId/pages")) { header("Authorization", authHeader()) }.body()

    override suspend fun correctSegment(jobId: String, segmentId: String, translatedText: String): TranslationJobDto =
        client.patch(auth("/translations/$jobId/segments/$segmentId")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
            setBody(SegmentCorrectionRequest(translatedText))
        }.body()

    override suspend fun finalizeTranslation(jobId: String): TranslationJobDto =
        client.post(auth("/translations/$jobId/finalize")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
        }.body()

    override suspend fun getEntitlements(): EntitlementDto =
        client.get(auth("/billing/entitlements")) { header("Authorization", authHeader()) }.body()

    override suspend fun verifyPurchase(productId: String, purchaseToken: String): EntitlementDto =
        client.post(auth("/billing/google-play/verify")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
            setBody(VerifyPurchaseRequest(productId, purchaseToken))
        }.body()

    override suspend fun restore(platform: String): EntitlementDto =
        client.post(auth("/billing/restore")) {
            parameter("platform", platform)
            header("Authorization", authHeader())
        }.body()

    override suspend fun logout() {
        client.post(auth("/auth/logout")) { header("Authorization", authHeader()) }
    }

    override suspend fun search(query: String, limit: Int): List<SearchHitDto> =
        client.get(auth("/search")) {
            parameter("q", query)
            parameter("limit", limit)
            header("Authorization", authHeader())
        }.body<SearchResponseDto>().results

    override suspend fun listReminders(): List<ReminderDto> =
        client.get(auth("/reminders")) { header("Authorization", authHeader()) }.body()

    override suspend fun createReminder(request: CreateReminderRequest): ReminderDto =
        client.post(auth("/reminders")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
            setBody(request)
        }.body()

    override suspend fun updateReminder(id: String, status: String): ReminderDto =
        client.patch(auth("/reminders/$id")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
            setBody(UpdateReminderRequest(status))
        }.body()

    override suspend fun deleteReminder(id: String) {
        client.delete(auth("/reminders/$id")) { header("Authorization", authHeader()) }
    }

    override suspend fun exportAccount(): kotlinx.serialization.json.JsonObject =
        client.post(auth("/account/export")) { header("Authorization", authHeader()) }.body()

    override suspend fun deleteAccount(): AccountDeleteDto =
        client.delete(auth("/account")) { header("Authorization", authHeader()) }.body()

    override suspend fun listTags(documentId: String): List<TagDto> =
        client.get(auth("/documents/$documentId/tags")) { header("Authorization", authHeader()) }.body()

    override suspend fun addTag(documentId: String, name: String): List<TagDto> =
        client.post(auth("/documents/$documentId/tags")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
            setBody(kotlinx.serialization.json.buildJsonObject {
                put("name", kotlinx.serialization.json.JsonPrimitive(name))
            })
        }.body()

    override suspend fun removeTag(documentId: String, tagId: String) {
        client.delete(auth("/documents/$documentId/tags/$tagId")) { header("Authorization", authHeader()) }
    }

    override suspend fun streamProcessing(documentId: String, onStatus: (ProcessingStatusDto) -> Unit) {
        client.prepareGet(auth("/documents/$documentId/processing/stream")) {
            header("Authorization", authHeader())
            header("Accept", "text/event-stream")
        }.execute { response ->
            val channel = response.bodyAsChannel()
            while (!channel.isClosedForRead) {
                val line = channel.readUTF8Line() ?: break
                if (line.startsWith("data:")) {
                    val data = line.removePrefix("data:").trim()
                    if (data.isNotEmpty()) {
                        runCatching { sseJson.decodeFromString<ProcessingStatusDto>(data) }
                            .onSuccess(onStatus)
                    }
                }
            }
        }
    }

    override fun close() = client.close()

    companion object {
        // 10.0.2.2 maps to the host's localhost from the Android emulator.
        const val DEFAULT_BASE_URL = "http://10.0.2.2:8080"
    }
}
