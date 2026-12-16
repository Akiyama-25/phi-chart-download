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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.akiyama.phichartdl.data.ChartEntry
import com.akiyama.phichartdl.data.Difficulty
import com.akiyama.phichartdl.data.SongInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongDetailSheet(
    song: SongInfo,
    defaultSelected: Set<Difficulty>,
    thumbnailUrl: String,
    onDismiss: () -> Unit,
    onExportSelected: (List<ChartEntry>) -> Unit
) {
    val checkedMap = remember(song.id, song.charts.size) {
        mutableStateMapOf<Difficulty, Boolean>().apply {
            val anyDefaultMatch = song.charts.any { it.difficulty in defaultSelected }
            song.charts.forEach { entry ->
                put(
                    entry.difficulty,
                    if (anyDefaultMatch) entry.difficulty in defaultSelected else true
                )
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = song.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = song.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "曲师: ${song.composer} · 曲绘: ${song.illustrator}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "ID: ${song.id} · 原始官方 JSON 直出（完整保留 blockAreaList 噪域）",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = "选择要导出的难度",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                song.charts.forEach { chart ->
                    val checked = checkedMap[chart.difficulty] == true
                    Surface(
                        onClick = { checkedMap[chart.difficulty] = !checked },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { checkedMap[chart.difficulty] = it }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${chart.difficulty.code}  Lv.${chart.levelConstant}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "谱师: ${chart.charter}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            val selectedCharts = song.charts.filter { checkedMap[it.difficulty] == true }
            Button(
                onClick = { onExportSelected(selectedCharts) },
                enabled = selectedCharts.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("导出 ${selectedCharts.size} 个 Phira (.pez) 谱面")
            }
        }
    }
}
