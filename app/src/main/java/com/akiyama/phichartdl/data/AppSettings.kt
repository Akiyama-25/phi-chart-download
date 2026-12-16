package com.akiyama.phichartdl.data

import android.content.Context
import android.net.Uri

data class UserPreferences(
    val rawBaseUrl: String = DEFAULT_RAW_BASE_URL,
    val illustrationQuality: IllustrationQuality = IllustrationQuality.HIGH,
    val customTreeUri: String? = null,
    val useSongNameInFile: Boolean = false
) {
    val parsedTreeUri: Uri? get() = customTreeUri?.takeIf { it.isNotBlank() }?.let(Uri::parse)

    companion object {
        const val DEFAULT_RAW_BASE_URL = "https://raw.githubusercontent.com/7aGiven/Phigros_Resource"
        val PRESET_MIRRORS = listOf(
            "GitHub 直连" to DEFAULT_RAW_BASE_URL,
            "gh-proxy.com 镜像" to "https://gh-proxy.com/https://raw.githubusercontent.com/7aGiven/Phigros_Resource",
            "ghfast.top 镜像" to "https://ghfast.top/https://raw.githubusercontent.com/7aGiven/Phigros_Resource"
        )
    }
}

class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("phichartdl_prefs", Context.MODE_PRIVATE)

    fun load(): UserPreferences {
        val rawBaseUrl = prefs.getString(KEY_RAW_BASE_URL, UserPreferences.DEFAULT_RAW_BASE_URL)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: UserPreferences.DEFAULT_RAW_BASE_URL
        val qualityName = prefs.getString(KEY_ILLUST_QUALITY, IllustrationQuality.HIGH.name)
        val quality = IllustrationQuality.entries.firstOrNull { it.name == qualityName }
            ?: IllustrationQuality.HIGH
        val treeUri = prefs.getString(KEY_TREE_URI, null)
        val useSongName = prefs.getBoolean(KEY_USE_SONG_NAME, false)
        return UserPreferences(
            rawBaseUrl = rawBaseUrl,
            illustrationQuality = quality,
            customTreeUri = treeUri,
            useSongNameInFile = useSongName
        )
    }

    fun save(updated: UserPreferences) {
        prefs.edit()
            .putString(KEY_RAW_BASE_URL, updated.rawBaseUrl.trim())
            .putString(KEY_ILLUST_QUALITY, updated.illustrationQuality.name)
            .putString(KEY_TREE_URI, updated.customTreeUri)
            .putBoolean(KEY_USE_SONG_NAME, updated.useSongNameInFile)
            .apply()
    }

    companion object {
        private const val KEY_RAW_BASE_URL = "raw_base_url"
        private const val KEY_ILLUST_QUALITY = "illust_quality"
        private const val KEY_TREE_URI = "custom_tree_uri"
        private const val KEY_USE_SONG_NAME = "use_song_name"
    }
}
