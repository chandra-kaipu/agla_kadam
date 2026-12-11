package com.aglakadam.app.core.network

import com.aglakadam.app.BuildConfig
import java.util.concurrent.TimeUnit
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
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

class BackendClient(
    private val baseUrl: String = BuildConfig.BACKEND_BASE_URL
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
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
}
