package com.akiyama.phichartdl.ui.screens

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.akiyama.phichartdl.data.Difficulty
import com.akiyama.phichartdl.data.SongInfo
import com.akiyama.phichartdl.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onPickExportDirectory: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    if (state.multiSelectMode) {
                        Text("已选择 ${state.selectedSongIds.size} 首")
                    } else {
                        Column {
                            Text("PhiChartDL", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "7aGiven/Phigros_Resource · 保留噪域",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (state.multiSelectMode) {
                        IconButton(onClick = viewModel::clearSelection) {
                            Icon(Icons.Rounded.Close, contentDescription = "退出多选")
                        }
                    }
                },
                actions = {
                    if (state.multiSelectMode) {
                        IconButton(onClick = viewModel::selectAllFiltered) {
                            Icon(Icons.Rounded.SelectAll, contentDescription = "全选")
                        }
                    } else {
                        IconButton(onClick = viewModel::cycleSortOrder) {
                            Icon(Icons.Rounded.Sort, contentDescription = "切换排序")
                        }
                        IconButton(onClick = viewModel::refreshCatalog) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新曲库")
                        }
                    }
                    IconButton(onClick = { viewModel.setDownloadsSheetVisible(true) }) {
                        BadgedBox(
                            badge = {
                                if (state.activeDownloadCount > 0) {
                                    Badge { Text("${state.activeDownloadCount}") }
                                }
                            }
                        ) {
                            Icon(
                                if (state.activeDownloadCount > 0) Icons.Rounded.Downloading
                                else Icons.Rounded.Download,
                                contentDescription = "导出队列"
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.setSettingsDialogVisible(true) }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "设置")
                    }
                }
            )
        },
        floatingActionButton = {
            if (state.multiSelectMode && state.selectedSongIds.isNotEmpty()) {
                val diffLabel = state.selectedDifficulties
                    .sortedBy { it.index }
                    .joinToString("/") { it.code }
                ExtendedFloatingActionButton(
                    onClick = viewModel::enqueueBatchDownload,
                    icon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    text = { Text("批量导出 $diffLabel (${state.selectedSongIds.size})") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                placeholder = { Text("搜索曲名 / 曲师 / 谱师 / ID...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "清空")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Text(
                        text = "默认难度:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(Difficulty.entries) { diff ->
                    FilterChip(
                        selected = diff in state.selectedDifficulties,
                        onClick = { viewModel.toggleDifficultyFilter(diff) },
                        label = { Text(diff.code) }
                    )
                }
                item {
                    FilterChip(
                        selected = state.onlyWithAt,
                        onClick = viewModel::toggleOnlyWithAt,
                        label = { Text("仅含 AT") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.onlyWithSp,
                        onClick = viewModel::toggleOnlyWithSp,
                        label = { Text("仅含 SP") }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "共 ${state.filteredSongs.size} 首曲目 · 长按多选批量导出",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = state.sortOrder.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            when {
                state.isLoadingCatalog -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text("正在拉取 Phigros_Resource 曲库...")
                        }
                    }
                }

                state.catalogError != null -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = state.catalogError ?: "加载失败",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(onClick = viewModel::refreshCatalog) {
                                    Text("重试")
                                }
                                Button(onClick = { viewModel.setSettingsDialogVisible(true) }) {
                                    Text("切换镜像源")
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.filteredSongs, key = { it.id }) { song ->
                            val isSelected = song.id in state.selectedSongIds
                            SongCard(
                                song = song,
                                thumbnailUrl = viewModel.repository.thumbnailUrl(
                                    state.preferences.rawBaseUrl,
                                    song.id
                                ),
                                selected = isSelected,
                                onClick = {
                                    if (state.multiSelectMode) {
                                        viewModel.toggleMultiSelect(song.id)
                                    } else {
                                        viewModel.openSongSheet(song)
                                    }
                                },
                                onLongClick = { viewModel.toggleMultiSelect(song.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    state.activeSongForSheet?.let { song ->
        SongDetailSheet(
            song = song,
            defaultSelected = state.selectedDifficulties,
            thumbnailUrl = viewModel.repository.thumbnailUrl(state.preferences.rawBaseUrl, song.id),
            onDismiss = viewModel::closeSongSheet,
            onExportSelected = { chosenCharts ->
                viewModel.enqueueCharts(song, chosenCharts)
                viewModel.closeSongSheet()
                viewModel.setDownloadsSheetVisible(true)
            }
        )
    }

    if (state.showDownloadsSheet) {
        DownloadsSheet(
            tasks = state.tasks,
            onDismiss = { viewModel.setDownloadsSheetVisible(false) },
            onCancel = viewModel::cancelTask,
            onClearFinished = viewModel::clearFinishedTasks,
            onShare = { task ->
                viewModel.createShareIntent(task)?.let { intent ->
                    context.startActivity(Intent.createChooser(intent, "分享 Phira 谱面包"))
                }
            },
            onOpenWithPhira = { task ->
                viewModel.createOpenWithPhiraIntent(task)?.let { intent ->
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, "使用 Phira 打开"))
                    }
                }
            }
        )
    }

    if (state.showSettingsDialog) {
        SettingsDialog(
            current = state.preferences,
            onDismiss = { viewModel.setSettingsDialogVisible(false) },
            onPickDirectory = onPickExportDirectory,
            onClearDirectory = {
                viewModel.updatePreferences(
                    state.preferences.copy(customTreeUri = null),
                    reloadIfSourceChanged = false
                )
            },
            onSave = { updated -> viewModel.updatePreferences(updated) }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun SongCard(
    song: SongInfo,
    thumbnailUrl: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 84.dp, height = 52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = song.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "已选中",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.composer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    song.charts.forEach { chart ->
                        val isSp = chart.difficulty == Difficulty.SP
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSp) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        ) {
                            Text(
                                text = "${chart.difficulty.code} ${chart.levelConstant}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                color = if (isSp) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
