package com.aamnnr.duitku.data.remote

import com.aamnnr.duitku.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Error dari server AI yang pesannya aman ditampilkan ke pengguna. */
class AiException(val code: String, message: String) : Exception(message)

// --- Kontrak Worker AI (lihat worker/src) ------------------------------------

@Serializable
data class CategoryRef(val id: String, val name: String, val type: String)

@Serializable
data class WalletRef(val id: String, val name: String)

@Serializable
data class LedgerContext(val categories: List<CategoryRef>, val wallets: List<WalletRef>, val today: String)

@Serializable
data class ChatTurn(val role: String, val text: String)

@Serializable
data class AssistantRequest(
    val message: String,
    val context: LedgerContext,
    val summary: JsonObject? = null,
    val history: List<ChatTurn> = emptyList(),
)

@Serializable
data class AssistantResponse(val kind: String, val answer: String, val transactions: List<DraftPayload> = emptyList())

@Serializable
data class ScanRequest(
    @SerialName("image_base64") val imageBase64: String,
    @SerialName("mime_type") val mimeType: String,
    val context: LedgerContext,
)

@Serializable
data class ReceiptItem(val name: String, val amount: Long)

@Serializable
data class ScanResponse(
    @SerialName("is_receipt") val isReceipt: Boolean,
    val merchant: String? = null,
    val items: List<ReceiptItem> = emptyList(),
    val draft: DraftPayload? = null,
)

/**
 * Asisten AI & scan struk lewat Worker AI di Cloudflare Workers (worker/). Tanpa akun dan tanpa database:
 * aplikasi mengirim token aplikasi, Worker menyimpan kunci Gemini sebagai secret.
 * Bila AI_BASE_URL/AI_APP_TOKEN belum diisi di local.properties, [isConfigured] = false.
 */
class AiService {
    val isConfigured: Boolean = BuildConfig.AI_BASE_URL.isNotBlank() && BuildConfig.AI_APP_TOKEN.isNotBlank()

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    // Gemini bisa butuh > 10 detik; tanpa socketTimeout, OkHttp memakai batas baca bawaan 10 detik.
    private val http by lazy {
        HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = 90_000
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = 90_000
            }
        }
    }

    suspend fun askAssistant(req: AssistantRequest): AssistantResponse =
        json.decodeFromString(call("ai-assistant", json.encodeToString(AssistantRequest.serializer(), req)))

    suspend fun scanReceipt(req: ScanRequest): ScanResponse =
        json.decodeFromString(call("scan-receipt", json.encodeToString(ScanRequest.serializer(), req)))

    private suspend fun call(path: String, body: String): String {
        if (!isConfigured) {
            throw AiException("not_configured", "Fitur AI belum diatur. Isi AI_BASE_URL dan AI_APP_TOKEN di local.properties lalu build ulang.")
        }
        val res = post(path, body)
        val text = res.bodyAsText()
        if (!res.status.isSuccess()) {
            val err = runCatching { json.parseToJsonElement(text).jsonObject["error"]?.jsonObject }.getOrNull()
            throw AiException(
                err?.get("code")?.jsonPrimitive?.content ?: "http_${res.status.value}",
                err?.get("message")?.jsonPrimitive?.content ?: "Server AI sedang bermasalah (${res.status.value}). Coba lagi nanti.",
            )
        }
        return text
    }

    private suspend fun post(path: String, body: String): HttpResponse = try {
        http.post("${BuildConfig.AI_BASE_URL.trimEnd('/')}/$path") {
            header("Authorization", "Bearer ${BuildConfig.AI_APP_TOKEN}")
            setBody(TextContent(body, ContentType.Application.Json))
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.w("AiService", "Panggilan $path gagal", e)
        throw when (e) {
            is io.ktor.client.plugins.HttpRequestTimeoutException,
            is java.net.SocketTimeoutException,
            is io.ktor.client.network.sockets.SocketTimeoutException,
            -> AiException("timeout", "Server terlalu lama menjawab. Layanan AI mungkin sedang sibuk, coba lagi sebentar.")
            is java.net.UnknownHostException,
            is java.net.ConnectException,
            -> AiException("network", "Tidak bisa terhubung ke server AI. Periksa koneksi internet.")
            else -> AiException("network", "Gagal menghubungi server AI (${e.javaClass.simpleName}). Coba lagi.")
        }
    }
}
