package com.aglakadam.app.core.network

import com.aglakadam.app.BuildConfig
import com.aglakadam.app.core.model.AppErrorKind
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.model.FormAnalysisSource
import com.aglakadam.app.core.scanning.ScanFlowLog
import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Base64
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor

@Serializable
data class HealthResponse(
    val status: String,
    @SerialName("privacy_tier_mode") val privacyTierMode: String
)

@Serializable
data class ClientModelConfigResponse(
    @SerialName("primary_vision_model") val primaryVisionModel: String,
    @SerialName("live_audio_model") val liveAudioModel: String,
    @SerialName("backup_reasoning_model") val backupReasoningModel: String,
    @SerialName("openrouter_zdr_enforced") val openrouterZdrEnforced: Boolean,
    @SerialName("real_user_data_allowed") val realUserDataAllowed: Boolean
)

@Serializable
private data class AnalyzeFormRequestBody(
    @SerialName("language_code") val languageCode: String,
    @SerialName("service_hint") val serviceHint: String,
    @SerialName("ocr_hint") val ocrHint: String = "",
    @SerialName("is_dummy_form") val isDummyForm: Boolean = false,
    @SerialName("pages_base64") val pagesBase64: List<String>
)

@Serializable
data class AnalyzeFormResult(
    @SerialName("provider_used") val providerUsed: String,
    @SerialName("model_used") val modelUsed: String,
    val analysis: FormAnalysisResponse,
    val warnings: List<String> = emptyList()
)

@Serializable
private data class ComplaintOrganizeRequestBody(
    @SerialName("language_code") val languageCode: String,
    @SerialName("station_name") val stationName: String,
    @SerialName("applicant_name") val applicantName: String,
    @SerialName("applicant_address") val applicantAddress: String,
    @SerialName("incident_date") val incidentDate: String,
    @SerialName("incident_place") val incidentPlace: String,
    @SerialName("user_spoken_words") val userSpokenWords: String,
    @SerialName("is_dummy_form") val isDummyForm: Boolean = false
)

@Serializable
data class ComplaintOrganizeResult(
    @SerialName("provider_used") val providerUsed: String,
    @SerialName("model_used") val modelUsed: String,
    @SerialName("draft_text") val draftText: String
)

class BackendHttpException(val statusCode: Int) : IOException("Backend HTTP $statusCode")

object BackendErrorMapper {
    fun mapErrorKind(throwable: Throwable, networkAvailable: Boolean = true): AppErrorKind {
        if (!networkAvailable) return AppErrorKind.NO_INTERNET
        if (throwable is BackendHttpException) {
            return when (throwable.statusCode) {
                403 -> AppErrorKind.BACKEND_NOT_CONFIGURED
                429, 503 -> AppErrorKind.BACKEND_BUSY
                else -> AppErrorKind.MODEL_FAILURE
            }
        }
        if (throwable is UnknownHostException || throwable is NoRouteToHostException) {
            return AppErrorKind.NO_INTERNET
        }
        if (throwable is ConnectException || throwable is SocketTimeoutException || throwable is IOException) {
            return AppErrorKind.SERVER_UNREACHABLE
        }
        return AppErrorKind.MODEL_FAILURE
    }
}

class BackendClient(
    private val baseUrl: String = BuildConfig.BACKEND_BASE_URL
) {
    companion object {
        // Backend calls Gemini (<= 25s) then OpenRouter backup (<= 25s); readTimeout must exceed 50s.
        const val PROVIDER_CALL_TIMEOUT_SECONDS = 25L
        const val CLIENT_READ_TIMEOUT_SECONDS = 65L
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .readTimeout(CLIENT_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                })
            }
        }
        .build()

    fun fetchConfigSync(): Result<ClientModelConfigResponse> = runCatching {
        val url = baseUrl.trimEnd('/') + "/v1/config"
        ScanFlowLog.d("request method=GET url=$url")
        val request = Request.Builder().url(url).get().build()
        try {
            client.newCall(request).execute().use { response ->
                ScanFlowLog.d("response method=GET url=$url status=${response.code}")
                if (!response.isSuccessful) {
                    throw BackendHttpException(response.code)
                }
                val body = response.body?.string().orEmpty()
                json.decodeFromString(ClientModelConfigResponse.serializer(), body)
            }
        } catch (ex: Exception) {
            ScanFlowLog.w("requestError method=GET url=$url error=${ex::class.simpleName}")
            throw ex
        }
    }

    /**
     * Uploads ONLY pre-masked JPEG copies (never raw unmasked scans).
     */
    fun analyzeMaskedPagesSync(
        languageCode: String,
        serviceHint: String,
        maskedImageFiles: List<File>,
        isDummyForm: Boolean = false,
        onCallCreated: ((okhttp3.Call) -> Unit)? = null
    ): Result<AnalyzeFormResult> = runCatching {
        require(maskedImageFiles.isNotEmpty()) { "At least one masked page is required" }
        val encodedPages = maskedImageFiles.map { file ->
            val bytes = file.readBytes()
            Base64.getEncoder().encodeToString(bytes)
        }
        val payload = AnalyzeFormRequestBody(
            languageCode = languageCode,
            serviceHint = serviceHint,
            isDummyForm = isDummyForm,
            pagesBase64 = encodedPages
        )
        val url = baseUrl.trimEnd('/') + "/v1/forms/analyze"
        ScanFlowLog.d(
            "request method=POST url=$url pages=${encodedPages.size} isDummyForm=$isDummyForm"
        )
        val request = Request.Builder()
            .url(url)
            .post(json.encodeToString(payload).toRequestBody(jsonMediaType))
            .build()
        try {
            val call = client.newCall(request)
            onCallCreated?.invoke(call)
            call.execute().use { response ->
                ScanFlowLog.d("response method=POST url=$url status=${response.code}")
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw BackendHttpException(response.code)
                }
                val decoded = json.decodeFromString(AnalyzeFormResult.serializer(), body)
                val result = decoded.copy(
                    analysis = decoded.analysis.copy(analysisSource = FormAnalysisSource.CLOUD_AI_READ)
                )
                ScanFlowLog.d(
                    String.format(
                        Locale.US,
                        "analysisDecoded fieldCount=%d validatedFieldCount=%d needsRescan=%s confidence=%.2f",
                        result.analysis.fields.size,
                        result.analysis.validatedFields().size,
                        result.analysis.needsRescan,
                        result.analysis.overallConfidence
                    )
                )
                result
            }
        } catch (ex: Exception) {
            ScanFlowLog.w("requestError method=POST url=$url error=${ex::class.simpleName}")
            throw ex
        }
    }

    fun organizeComplaintSync(
        languageCode: String,
        stationName: String,
        applicantName: String,
        applicantAddress: String,
        incidentDate: String,
        incidentPlace: String,
        userSpokenWords: String
    ): Result<ComplaintOrganizeResult> = runCatching {
        val payload = ComplaintOrganizeRequestBody(
            languageCode = languageCode,
            stationName = stationName,
            applicantName = applicantName,
            applicantAddress = applicantAddress,
            incidentDate = incidentDate,
            incidentPlace = incidentPlace,
            userSpokenWords = userSpokenWords
        )
        val url = baseUrl.trimEnd('/') + "/v1/complaints/organize"
        val request = Request.Builder()
            .url(url)
            .post(json.encodeToString(payload).toRequestBody(jsonMediaType))
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw BackendHttpException(response.code)
            }
            json.decodeFromString(ComplaintOrganizeResult.serializer(), body)
        }
    }
}
