package com.foliomind.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Ktor HTTP client + repository for the FolioMind backend (/api/v1). Bearer token is supplied by
 * [tokenProvider] (real OIDC is a tracked follow-up; a dev token keeps the flow compiling and
 * runnable against a local backend). Base URL defaults to the Android emulator host.
 */
class FolioApi(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val tokenProvider: () -> String = { "dev-token" }
) {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
                encodeDefaults = true
            })
        }
    }

    private fun auth(path: String) = "$baseUrl/api/v1$path"
    private fun authHeader() = "Bearer ${tokenProvider()}"

    suspend fun listDocuments(limit: Int = 50): List<DocumentDto> =
        client.get(auth("/documents")) {
            parameter("limit", limit)
            header("Authorization", authHeader())
        }.body()

    suspend fun getDocument(id: String): DocumentDto =
        client.get(auth("/documents/$id")) { header("Authorization", authHeader()) }.body()

    suspend fun createUploadIntent(request: UploadIntentRequest): UploadIntentResponse =
        client.post(auth("/documents/upload-intents")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
            setBody(request)
        }.body()

    suspend fun ask(request: AskRequest): AskResponse =
        client.post(auth("/assistant/answers")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
            setBody(request)
        }.body()

    suspend fun summarize(documentId: String): SummaryResponse =
        client.post(auth("/documents/$documentId/summaries")) {
            contentType(ContentType.Application.Json)
            header("Authorization", authHeader())
        }.body()

    fun close() = client.close()

    companion object {
        // 10.0.2.2 maps to the host's localhost from the Android emulator.
        const val DEFAULT_BASE_URL = "http://10.0.2.2:8080"
    }
}
