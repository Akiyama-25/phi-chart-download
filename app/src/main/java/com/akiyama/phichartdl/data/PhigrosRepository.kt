package com.akiyama.phichartdl.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class PhigrosRepository {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun buildResourceUrl(baseUrl: String, vararg segments: String): HttpUrl {
        val cleaned = baseUrl.trim().trimEnd('/')
        val parsed = cleaned.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("无效的 GitHub Raw 源地址: $baseUrl")
        val builder = parsed.newBuilder()
        for (segment in segments) {
            builder.addPathSegment(segment)
        }
        return builder.build()
    }

    fun thumbnailUrl(baseUrl: String, songId: String): String {
        return runCatching {
            buildResourceUrl(baseUrl, "illustrationLowRes", "$songId.png").toString()
        }.getOrDefault("")
    }

    private val knownSpSongIds = setOf(
        "Message.くるぶっこちゃん"
    )

    private fun fetchSpSongIdsFromGitTree(): Set<String> {
        return runCatching {
            val request = Request.Builder()
                .url("https://api.github.com/repos/7aGiven/Phigros_Resource/git/trees/chart?recursive=1")
                .header("User-Agent", "PhiChartDL-Android/1.0")
                .header("Accept", "application/vnd.github+json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching emptySet()
                val body = response.body?.string() ?: return@runCatching emptySet()
                val tree = JSONObject(body).optJSONArray("tree") ?: return@runCatching emptySet()
                val result = mutableSetOf<String>()
                for (i in 0 until tree.length()) {
                    val item = tree.optJSONObject(i) ?: continue
                    if (item.optString("type") != "blob") continue
                    val path = item.optString("path")
                    if (path.endsWith("/SP.json", ignoreCase = true)) {
                        val folder = path.substringBefore("/")
                        val songId = if (folder.endsWith(".0")) folder.dropLast(2) else folder
                        if (songId.isNotEmpty()) result.add(songId)
                    }
                }
                result
            }
        }.getOrDefault(emptySet())
    }

    suspend fun hasChartFile(baseUrl: String, songId: String, difficulty: Difficulty): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = buildResourceUrl(baseUrl, "chart", "$songId.0", "${difficulty.code}.json")
                val request = Request.Builder()
                    .url(url)
                    .head()
                    .header("User-Agent", "PhiChartDL-Android/1.0")
                    .build()
                client.newCall(request).execute().use { it.isSuccessful }
            }.getOrDefault(false)
        }

    suspend fun fetchCatalog(baseUrl: String): List<SongInfo> = withContext(Dispatchers.IO) {
        val spSongIds = knownSpSongIds + fetchSpSongIdsFromGitTree()
        val infoText = downloadText(buildResourceUrl(baseUrl, "info", "info.tsv"))
        val diffText = downloadText(buildResourceUrl(baseUrl, "info", "difficulty.tsv"))

        val diffMap = mutableMapOf<String, List<String>>()
        for (line in diffText.lineSequence()) {
            if (line.isBlank()) continue
            val cols = line.split("\t")
            if (cols.size >= 2) {
                diffMap[cols[0]] = cols.drop(1)
            }
        }

        val songs = mutableListOf<SongInfo>()
        for (line in infoText.lineSequence()) {
            if (line.isBlank()) continue
            val cols = line.split("\t")
            if (cols.size < 4) continue
            val id = cols[0]
            val name = cols[1]
            val composer = cols[2]
            val illustrator = cols[3]
            val charters = cols.drop(4)
            val diffs = diffMap[id].orEmpty()

            val chartEntries = diffs.mapIndexedNotNull { idx, constant ->
                val difficulty = Difficulty.fromIndex(idx) ?: return@mapIndexedNotNull null
                val charter = charters.getOrElse(idx) { "" }.ifBlank { "Unknown" }
                ChartEntry(
                    difficulty = difficulty,
                    levelConstant = constant.trim(),
                    charter = charter
                )
            }.toMutableList()

            if (id in spSongIds && chartEntries.none { it.difficulty == Difficulty.SP }) {
                val spCharter = charters.getOrElse(Difficulty.SP.index) { "" }.ifBlank { "SP" }
                chartEntries.add(
                    ChartEntry(
                        difficulty = Difficulty.SP,
                        levelConstant = "?",
                        charter = spCharter
                    )
                )
            }

            if (chartEntries.isNotEmpty()) {
                songs.add(
                    SongInfo(
                        id = id,
                        name = name,
                        composer = composer,
                        illustrator = illustrator,
                        charts = chartEntries
                    )
                )
            }
        }
        songs
    }

    /**
     * 从 7aGiven/Phigros_Resource 的 chart 分支直接下载原始谱面 JSON 字节流。
     * 不做任何重序列化或格式转换，100% 保留 blockAreaList（噪域）及其他全部字段。
     */
    suspend fun downloadRawChart(baseUrl: String, songId: String, difficulty: Difficulty): ByteArray =
        withContext(Dispatchers.IO) {
            val url = buildResourceUrl(baseUrl, "chart", "$songId.0", "${difficulty.code}.json")
            downloadBytes(url)
        }

    suspend fun downloadAudio(baseUrl: String, songId: String): ByteArray =
        withContext(Dispatchers.IO) {
            val url = buildResourceUrl(baseUrl, "music", "$songId.ogg")
            downloadBytes(url)
        }

    suspend fun downloadIllustration(
        baseUrl: String,
        songId: String,
        difficulty: Difficulty,
        quality: IllustrationQuality
    ): ByteArray = withContext(Dispatchers.IO) {
        val candidates = listOf(
            buildResourceUrl(baseUrl, quality.branch, "$songId.png"),
            buildResourceUrl(baseUrl, quality.branch, "${songId}_${difficulty.code}.png"),
            // 如果选了高清但缺失，则回退低清
            buildResourceUrl(baseUrl, IllustrationQuality.LOW.branch, "$songId.png"),
            buildResourceUrl(baseUrl, IllustrationQuality.LOW.branch, "${songId}_${difficulty.code}.png")
        ).distinct()

        var lastError: Exception? = null
        for (url in candidates) {
            try {
                return@withContext downloadBytes(url)
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError ?: IOException("未找到曲绘文件: $songId")
    }

    /**
     * 仅做只读检查，用于展示谱面版本和噪域（blockAreaList）对象数量，绝不修改原始字节。
     */
    fun inspectChartReadOnly(rawChartBytes: ByteArray): ChartInspection {
        return runCatching {
            val json = JSONObject(rawChartBytes.toString(Charsets.UTF_8))
            val formatVersion = json.optInt("formatVersion", -1)
            val judgeLineCount = json.optJSONArray("judgeLineList")?.length() ?: 0
            val blockAreaCount = json.optJSONArray("blockAreaList")?.length() ?: 0
            ChartInspection(
                formatVersion = formatVersion,
                judgeLineCount = judgeLineCount,
                blockAreaCount = blockAreaCount
            )
        }.getOrElse {
            ChartInspection(formatVersion = -1, judgeLineCount = 0, blockAreaCount = 0)
        }
    }

    private fun downloadText(url: HttpUrl): String {
        return downloadBytes(url).toString(Charsets.UTF_8)
    }

    private fun downloadBytes(url: HttpUrl): ByteArray {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "PhiChartDL-Android/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} (${url.encodedPath})")
            }
            return response.body?.bytes() ?: throw IOException("空响应体: $url")
        }
    }
}
