package com.akiyama.phichartdl.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportedPez(
    val fileName: String,
    val uri: Uri
)

object PezExporter {

    /**
     * 打包为标准 Phira .pez 文件（ZIP 容器），与 7aGiven/Phigros_Resource/phira.py 保持一致。
     * rawChartBytes 原样写入，确保 Phigros 4.0 的 blockAreaList（噪域）无损保留。
     */
    suspend fun exportPez(
        context: Context,
        song: SongInfo,
        chart: ChartEntry,
        rawChartBytes: ByteArray,
        audioBytes: ByteArray,
        illustrationBytes: ByteArray,
        prefs: UserPreferences
    ): ExportedPez = withContext(Dispatchers.IO) {
        val baseFileName = if (prefs.useSongNameInFile) {
            "${sanitizeFileName(song.name)}-${chart.difficulty.code}.pez"
        } else {
            "${sanitizeFileName(song.id)}-${chart.difficulty.code}.pez"
        }

        val infoTxt = buildString {
            appendLine("#")
            appendLine("Name: ${song.name}")
            appendLine("Song: ${song.id}.ogg")
            appendLine("Picture: ${song.id}.png")
            appendLine("Chart: ${song.id}.json")
            appendLine("Level: ${chart.difficulty.code} Lv.${chart.levelConstant}")
            appendLine("Composer: ${song.composer}")
            appendLine("Illustrator: ${song.illustrator}")
            append("Charter: ${chart.charter}")
        }.toByteArray(Charsets.UTF_8)

        val customTreeUri = prefs.parsedTreeUri
        if (customTreeUri != null) {
            val treeDir = DocumentFile.fromTreeUri(context, customTreeUri)
                ?: throw IOException("无法访问已选择的导出目录，请在设置中重新授权")
            treeDir.findFile(baseFileName)?.delete()
            val targetDoc = treeDir.createFile("application/octet-stream", baseFileName)
                ?: throw IOException("无法在自定义目录创建文件: $baseFileName")
            context.contentResolver.openOutputStream(targetDoc.uri)?.use { out ->
                writeZipEntries(out, song.id, infoTxt, rawChartBytes, audioBytes, illustrationBytes)
            } ?: throw IOException("无法打开输出流: ${targetDoc.uri}")
            return@withContext ExportedPez(fileName = baseFileName, uri = targetDoc.uri)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, baseFileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/PhiChartDL")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("MediaStore 创建下载文件失败")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    writeZipEntries(out, song.id, infoTxt, rawChartBytes, audioBytes, illustrationBytes)
                } ?: throw IOException("无法写入 MediaStore 文件")
                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            ExportedPez(fileName = baseFileName, uri = uri)
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "PhiChartDL"
            )
            if (!downloadsDir.exists()) downloadsDir.mkdirs()
            val outFile = File(downloadsDir, baseFileName)
            FileOutputStream(outFile).use { out ->
                writeZipEntries(out, song.id, infoTxt, rawChartBytes, audioBytes, illustrationBytes)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            ExportedPez(fileName = baseFileName, uri = uri)
        }
    }

    private fun writeZipEntries(
        outputStream: OutputStream,
        songId: String,
        infoTxt: ByteArray,
        rawChartBytes: ByteArray,
        audioBytes: ByteArray,
        illustrationBytes: ByteArray
    ) {
        ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
            zip.putNextEntry(ZipEntry("info.txt"))
            zip.write(infoTxt)
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("$songId.json"))
            zip.write(rawChartBytes)
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("$songId.ogg"))
            zip.write(audioBytes)
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("$songId.png"))
            zip.write(illustrationBytes)
            zip.closeEntry()
        }
    }

    private fun sanitizeFileName(raw: String): String {
        val forbidden = setOf('\\', '/', ':', '*', '?', '"', '<', '>', '|')
        return raw.map { if (it in forbidden) '_' else it }.joinToString("").trim().ifEmpty { "chart" }
    }
}
