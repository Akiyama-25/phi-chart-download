package com.akiyama.phichartdl.data

import android.net.Uri

enum class Difficulty(val code: String, val index: Int) {
    EZ("EZ", 0),
    HD("HD", 1),
    IN("IN", 2),
    AT("AT", 3),
    SP("SP", 4);

    companion object {
        fun fromIndex(index: Int): Difficulty? = entries.firstOrNull { it.index == index }
    }
}

enum class IllustrationQuality(val branch: String, val label: String) {
    HIGH("illustration", "高清原图 (illustration)"),
    LOW("illustrationLowRes", "低清省流 (illustrationLowRes)")
}

data class ChartEntry(
    val difficulty: Difficulty,
    val levelConstant: String,
    val charter: String
)

data class SongInfo(
    val id: String,
    val name: String,
    val composer: String,
    val illustrator: String,
    val charts: List<ChartEntry>
) {
    fun chartFor(difficulty: Difficulty): ChartEntry? =
        charts.firstOrNull { it.difficulty == difficulty }

    val maxConstant: Double
        get() = charts.maxOfOrNull { it.levelConstant.toDoubleOrNull() ?: 0.0 } ?: 0.0
}

data class ChartInspection(
    val formatVersion: Int,
    val judgeLineCount: Int,
    val blockAreaCount: Int
) {
    val hasBlockAreas: Boolean get() = blockAreaCount > 0
}

enum class TaskState {
    QUEUED,
    DOWNLOADING_CHART,
    DOWNLOADING_AUDIO,
    DOWNLOADING_ILLUSTRATION,
    PACKING_PEZ,
    COMPLETED,
    FAILED
}

data class DownloadTaskItem(
    val taskId: String,
    val song: SongInfo,
    val chart: ChartEntry,
    val state: TaskState = TaskState.QUEUED,
    val progress: Float = 0f,
    val fileName: String = "",
    val outputUri: Uri? = null,
    val inspection: ChartInspection? = null,
    val errorMessage: String? = null
)
