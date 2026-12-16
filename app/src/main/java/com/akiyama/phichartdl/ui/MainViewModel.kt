package com.akiyama.phichartdl.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.akiyama.phichartdl.data.AppSettings
import com.akiyama.phichartdl.data.ChartEntry
import com.akiyama.phichartdl.data.Difficulty
import com.akiyama.phichartdl.data.DownloadTaskItem
import com.akiyama.phichartdl.data.PezExporter
import com.akiyama.phichartdl.data.PhigrosRepository
import com.akiyama.phichartdl.data.SongInfo
import com.akiyama.phichartdl.data.TaskState
import com.akiyama.phichartdl.data.UserPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SortOrder(val label: String) {
    DEFAULT("默认顺序"),
    NAME_ASC("曲名 A-Z"),
    DIFFICULTY_DESC("最高定数降序")
}

data class MainUiState(
    val isLoadingCatalog: Boolean = false,
    val catalogError: String? = null,
    val allSongs: List<SongInfo> = emptyList(),
    val searchQuery: String = "",
    val selectedDifficulties: Set<Difficulty> = setOf(Difficulty.IN, Difficulty.AT, Difficulty.SP),
    val onlyWithAt: Boolean = false,
    val onlyWithSp: Boolean = false,
    val sortOrder: SortOrder = SortOrder.DEFAULT,
    val multiSelectMode: Boolean = false,
    val selectedSongIds: Set<String> = emptySet(),
    val activeSongForSheet: SongInfo? = null,
    val showDownloadsSheet: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val tasks: List<DownloadTaskItem> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val snackbarMessage: String? = null
) {
    val filteredSongs: List<SongInfo>
        get() {
            val q = searchQuery.trim().lowercase()
            val base = allSongs.filter { song ->
                val matchesAt = !onlyWithAt || song.chartFor(Difficulty.AT) != null
                val matchesSp = !onlyWithSp || song.chartFor(Difficulty.SP) != null
                val matchesQuery = q.isEmpty() ||
                    song.name.lowercase().contains(q) ||
                    song.composer.lowercase().contains(q) ||
                    song.id.lowercase().contains(q) ||
                    song.charts.any { it.charter.lowercase().contains(q) }
                matchesAt && matchesSp && matchesQuery
            }
            return when (sortOrder) {
                SortOrder.DEFAULT -> base
                SortOrder.NAME_ASC -> base.sortedBy { it.name.lowercase() }
                SortOrder.DIFFICULTY_DESC -> base.sortedByDescending { it.maxConstant }
            }
        }

    val activeDownloadCount: Int
        get() = tasks.count {
            it.state != TaskState.COMPLETED && it.state != TaskState.FAILED
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = AppSettings(application)
    val repository = PhigrosRepository()

    private val _uiState = MutableStateFlow(MainUiState(preferences = settings.load()))
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val runningJobs = mutableMapOf<String, Job>()

    init {
        refreshCatalog()
    }

    fun refreshCatalog() {
        val baseUrl = _uiState.value.preferences.rawBaseUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCatalog = true, catalogError = null) }
            try {
                val songs = repository.fetchCatalog(baseUrl)
                _uiState.update {
                    it.copy(
                        isLoadingCatalog = false,
                        allSongs = songs,
                        catalogError = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingCatalog = false,
                        catalogError = e.message ?: "曲库加载失败，请检查网络或镜像源设置"
                    )
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleDifficultyFilter(difficulty: Difficulty) {
        _uiState.update { state ->
            val next = state.selectedDifficulties.toMutableSet()
            if (next.contains(difficulty)) {
                if (next.size > 1) next.remove(difficulty)
            } else {
                next.add(difficulty)
            }
            state.copy(selectedDifficulties = next)
        }
    }

    fun toggleOnlyWithAt() {
        _uiState.update { it.copy(onlyWithAt = !it.onlyWithAt) }
    }

    fun toggleOnlyWithSp() {
        _uiState.update { it.copy(onlyWithSp = !it.onlyWithSp) }
    }

    fun cycleSortOrder() {
        val entries = SortOrder.entries
        _uiState.update { state ->
            val nextIdx = (entries.indexOf(state.sortOrder) + 1) % entries.size
            state.copy(sortOrder = entries[nextIdx])
        }
    }

    fun openSongSheet(song: SongInfo) {
        _uiState.update { it.copy(activeSongForSheet = song) }
        if (song.chartFor(Difficulty.SP) == null) {
            val baseUrl = _uiState.value.preferences.rawBaseUrl
            viewModelScope.launch {
                if (repository.hasChartFile(baseUrl, song.id, Difficulty.SP)) {
                    val spEntry = ChartEntry(
                        difficulty = Difficulty.SP,
                        levelConstant = "?",
                        charter = "SP"
                    )
                    _uiState.update { state ->
                        val updatedSongs = state.allSongs.map { item ->
                            if (item.id == song.id && item.chartFor(Difficulty.SP) == null) {
                                item.copy(charts = item.charts + spEntry)
                            } else {
                                item
                            }
                        }
                        val updatedActive = state.activeSongForSheet?.let { active ->
                            if (active.id == song.id && active.chartFor(Difficulty.SP) == null) {
                                active.copy(charts = active.charts + spEntry)
                            } else {
                                active
                            }
                        }
                        state.copy(allSongs = updatedSongs, activeSongForSheet = updatedActive)
                    }
                }
            }
        }
    }

    fun closeSongSheet() {
        _uiState.update { it.copy(activeSongForSheet = null) }
    }

    fun setDownloadsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showDownloadsSheet = visible) }
    }

    fun setSettingsDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = visible) }
    }

    fun toggleMultiSelect(songId: String? = null) {
        _uiState.update { state ->
            if (!state.multiSelectMode) {
                val initSet = if (songId != null) setOf(songId) else emptySet()
                state.copy(multiSelectMode = true, selectedSongIds = initSet)
            } else if (songId != null) {
                val next = state.selectedSongIds.toMutableSet()
                if (!next.add(songId)) next.remove(songId)
                state.copy(
                    selectedSongIds = next,
                    multiSelectMode = next.isNotEmpty()
                )
            } else {
                state.copy(multiSelectMode = false, selectedSongIds = emptySet())
            }
        }
    }

    fun selectAllFiltered() {
        _uiState.update { state ->
            state.copy(
                multiSelectMode = true,
                selectedSongIds = state.filteredSongs.map { it.id }.toSet()
            )
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(multiSelectMode = false, selectedSongIds = emptySet()) }
    }

    fun updatePreferences(newPrefs: UserPreferences, reloadIfSourceChanged: Boolean = true) {
        val oldUrl = _uiState.value.preferences.rawBaseUrl
        settings.save(newPrefs)
        _uiState.update {
            it.copy(
                preferences = newPrefs,
                showSettingsDialog = false,
                snackbarMessage = "设置已保存"
            )
        }
        if (reloadIfSourceChanged && oldUrl != newPrefs.rawBaseUrl) {
            refreshCatalog()
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun enqueueBatchDownload() {
        val state = _uiState.value
        val selectedSongs = state.allSongs.filter { it.id in state.selectedSongIds }
        val diffs = state.selectedDifficulties
        var count = 0
        for (song in selectedSongs) {
            val matchingCharts = song.charts.filter { it.difficulty in diffs }
            if (matchingCharts.isNotEmpty()) {
                enqueueCharts(song, matchingCharts)
                count += matchingCharts.size
            }
        }
        _uiState.update {
            it.copy(
                multiSelectMode = false,
                selectedSongIds = emptySet(),
                showDownloadsSheet = count > 0,
                snackbarMessage = if (count > 0) "已加入 $count 个谱面导出任务" else "所选曲目不包含当前勾选的难度"
            )
        }
    }

    fun enqueueCharts(song: SongInfo, charts: List<ChartEntry>) {
        if (charts.isEmpty()) return
        val prefs = _uiState.value.preferences
        for (chart in charts) {
            val taskId = "${song.id}-${chart.difficulty.code}-${System.currentTimeMillis()}"
            val initialItem = DownloadTaskItem(
                taskId = taskId,
                song = song,
                chart = chart,
                state = TaskState.QUEUED,
                progress = 0.05f
            )
            _uiState.update { it.copy(tasks = listOf(initialItem) + it.tasks) }

            val job = viewModelScope.launch {
                try {
                    updateTask(taskId) {
                        it.copy(state = TaskState.DOWNLOADING_CHART, progress = 0.2f)
                    }
                    val rawChart = repository.downloadRawChart(
                        prefs.rawBaseUrl,
                        song.id,
                        chart.difficulty
                    )
                    val inspection = repository.inspectChartReadOnly(rawChart)

                    updateTask(taskId) {
                        it.copy(
                            state = TaskState.DOWNLOADING_AUDIO,
                            progress = 0.45f,
                            inspection = inspection
                        )
                    }
                    val audioBytes = repository.downloadAudio(prefs.rawBaseUrl, song.id)

                    updateTask(taskId) {
                        it.copy(state = TaskState.DOWNLOADING_ILLUSTRATION, progress = 0.72f)
                    }
                    val illustBytes = repository.downloadIllustration(
                        prefs.rawBaseUrl,
                        song.id,
                        chart.difficulty,
                        prefs.illustrationQuality
                    )

                    updateTask(taskId) {
                        it.copy(state = TaskState.PACKING_PEZ, progress = 0.9f)
                    }
                    val exported = PezExporter.exportPez(
                        context = getApplication(),
                        song = song,
                        chart = chart,
                        rawChartBytes = rawChart,
                        audioBytes = audioBytes,
                        illustrationBytes = illustBytes,
                        prefs = prefs
                    )

                    updateTask(taskId) {
                        it.copy(
                            state = TaskState.COMPLETED,
                            progress = 1f,
                            fileName = exported.fileName,
                            outputUri = exported.uri
                        )
                    }
                } catch (e: CancellationException) {
                    updateTask(taskId) {
                        it.copy(state = TaskState.FAILED, errorMessage = "已取消")
                    }
                } catch (e: Exception) {
                    updateTask(taskId) {
                        it.copy(
                            state = TaskState.FAILED,
                            errorMessage = e.message ?: "下载或打包失败"
                        )
                    }
                } finally {
                    runningJobs.remove(taskId)
                }
            }
            runningJobs[taskId] = job
        }
    }

    fun cancelTask(taskId: String) {
        runningJobs[taskId]?.cancel()
    }

    fun clearFinishedTasks() {
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.filter {
                    it.state != TaskState.COMPLETED && it.state != TaskState.FAILED
                }
            )
        }
    }

    fun createShareIntent(item: DownloadTaskItem): Intent? {
        val uri = item.outputUri ?: return null
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createOpenWithPhiraIntent(item: DownloadTaskItem): Intent? {
        val uri = item.outputUri ?: return null
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/octet-stream")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun updateTask(taskId: String, transform: (DownloadTaskItem) -> DownloadTaskItem) {
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.map { if (it.taskId == taskId) transform(it) else it }
            )
        }
    }
}
