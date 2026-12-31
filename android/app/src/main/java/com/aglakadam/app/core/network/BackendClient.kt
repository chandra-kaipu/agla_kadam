package com.aglakadam.app.core.network

import android.util.Base64
import com.aglakadam.app.BuildConfig
import com.aglakadam.app.core.model.FormAnalysisResponse
import java.io.File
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

class BackendClient(
    private val baseUrl: String = BuildConfig.BACKEND_BASE_URL
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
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
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Backend returned HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            json.decodeFromString(ClientModelConfigResponse.serializer(), body)
        }
    }

    /**
     * Uploads ONLY pre-masked JPEG copies (never raw unmasked scans).
     */
    fun analyzeMaskedPagesSync(
        languageCode: String,
        serviceHint: String,
        maskedImageFiles: List<File>,
        isDummyForm: Boolean = false
    ): Result<AnalyzeFormResult> = runCatching {
        require(maskedImageFiles.isNotEmpty()) { "At least one masked page is required" }
        val encodedPages = maskedImageFiles.map { file ->
            val bytes = file.readBytes()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
        val payload = AnalyzeFormRequestBody(
            languageCode = languageCode,
            serviceHint = serviceHint,
            isDummyForm = isDummyForm,
            pagesBase64 = encodedPages
        )
        val url = baseUrl.trimEnd('/') + "/v1/forms/analyze"
        val request = Request.Builder()
            .url(url)
            .post(json.encodeToString(payload).toRequestBody(jsonMediaType))
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("HTTP ${response.code}: $body")
            }
            json.decodeFromString(AnalyzeFormResult.serializer(), body)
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
                error("HTTP ${response.code}: $body")
            }
            json.decodeFromString(ComplaintOrganizeResult.serializer(), body)
        }
    }
}
