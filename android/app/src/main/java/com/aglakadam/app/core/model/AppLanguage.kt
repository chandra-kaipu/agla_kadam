package com.aglakadam.app.core.model

enum class AppLanguage(
    val code: String,
    val bcp47: String,
    val nativeLabel: String,
    val englishLabel: String
) {
    TELUGU(
        code = "te",
        bcp47 = "te-IN",
        nativeLabel = "తెలుగు",
        englishLabel = "Telugu"
    ),
    HINDI(
        code = "hi",
        bcp47 = "hi-IN",
        nativeLabel = "हिन्दी",
        englishLabel = "Hindi"
    ),
    ENGLISH(
        code = "en",
        bcp47 = "en-IN",
        nativeLabel = "English",
        englishLabel = "English"
    );

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

enum class ThemeMode(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    NIGHT("night");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: SYSTEM
    }
}
