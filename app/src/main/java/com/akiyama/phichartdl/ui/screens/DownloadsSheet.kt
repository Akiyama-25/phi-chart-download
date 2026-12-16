package com.akiyama.phichartdl.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.akiyama.phichartdl.data.DownloadTaskItem
import com.akiyama.phichartdl.data.TaskState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsSheet(
    tasks: List<DownloadTaskItem>,
    onDismiss: () -> Unit,
    onCancel: (String) -> Unit,
    onClearFinished: () -> Unit,
    onShare: (DownloadTaskItem) -> Unit,
    onOpenWithPhira: (DownloadTaskItem) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "导出队列 (${tasks.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (tasks.isNotEmpty()) {
                    TextButton(onClick = onClearFinished) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 2.dp))
                        Text("清理已完成")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (tasks.isEmpty()) {
                Text(
                    text = "暂无导出任务。点击曲目或长按多选即可开始导出 .pez 谱面包。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(tasks, key = { it.taskId }) { task ->
                        TaskRow(
                            task = task,
                            onCancel = { onCancel(task.taskId) },
                            onShare = { onShare(task) },
                            onOpenWithPhira = { onOpenWithPhira(task) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRow(
    task: DownloadTaskItem,
    onCancel: () -> Unit,
    onShare: () -> Unit,
    onOpenWithPhira: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${task.song.name} [${task.chart.difficulty.code} ${task.chart.levelConstant}]",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusLabel(task),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (task.state == TaskState.FAILED) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                when (task.state) {
                    TaskState.COMPLETED -> {
                        IconButton(onClick = onOpenWithPhira) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "打开")
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Rounded.Share, contentDescription = "分享")
                        }
                    }
                    TaskState.FAILED -> Unit
                    else -> {
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "取消")
                        }
                    }
                }
            }

            task.inspection?.let { info ->
                Spacer(Modifier.height(4.dp))
                val noiseText = if (info.hasBlockAreas) {
                    "已完整保留噪域 (blockAreaList: ${info.blockAreaCount} 项)"
                } else {
                    "无噪域字段 · 判定线 ${info.judgeLineCount} 条 (v${info.formatVersion})"
                }
                Text(
                    text = noiseText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (info.hasBlockAreas) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (task.state != TaskState.COMPLETED && task.state != TaskState.FAILED) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { task.progress },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun statusLabel(task: DownloadTaskItem): String = when (task.state) {
    TaskState.QUEUED -> "排队中..."
    TaskState.DOWNLOADING_CHART -> "正在下载 chart 分支原始 JSON..."
    TaskState.DOWNLOADING_AUDIO -> "正在下载音频 (.ogg)..."
    TaskState.DOWNLOADING_ILLUSTRATION -> "正在下载曲绘 (.png)..."
    TaskState.PACKING_PEZ -> "正在打包 Phira .pez..."
    TaskState.COMPLETED -> "已导出: ${task.fileName}"
    TaskState.FAILED -> "失败: ${task.errorMessage ?: "未知错误"}"
}
