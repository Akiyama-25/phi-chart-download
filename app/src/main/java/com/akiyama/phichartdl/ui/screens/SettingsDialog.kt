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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.akiyama.phichartdl.data.IllustrationQuality
import com.akiyama.phichartdl.data.UserPreferences

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    current: UserPreferences,
    onDismiss: () -> Unit,
    onPickDirectory: () -> Unit,
    onClearDirectory: () -> Unit,
    onSave: (UserPreferences) -> Unit
) {
    var rawBaseUrl by remember(current) { mutableStateOf(current.rawBaseUrl) }
    var quality by remember(current) { mutableStateOf(current.illustrationQuality) }
    var useSongName by remember(current) { mutableStateOf(current.useSongNameInFile) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("下载与导出设置") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("GitHub Raw 源地址", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = rawBaseUrl,
                    onValueChange = { rawBaseUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("仓库 Raw 基地址") }
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UserPreferences.PRESET_MIRRORS.forEach { (label, url) ->
                        FilterChip(
                            selected = rawBaseUrl.trim().trimEnd('/') == url,
                            onClick = { rawBaseUrl = url },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }

                Text("曲绘清晰度", style = MaterialTheme.typography.titleSmall)
                IllustrationQuality.entries.forEach { option ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = quality == option,
                            onClick = { quality = option }
                        )
                        Text(option.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("使用曲名命名 .pez", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "关闭则沿用 Phigros ID 命名",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = useSongName, onCheckedChange = { useSongName = it })
                }

                Text("导出位置", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (current.customTreeUri != null) {
                        "已选择自定义 SAF 目录"
                    } else {
                        "默认: Download/PhiChartDL/"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPickDirectory) {
                        Text("选择自定义目录")
                    }
                    if (current.customTreeUri != null) {
                        TextButton(onClick = onClearDirectory) {
                            Text("恢复默认")
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        current.copy(
                            rawBaseUrl = rawBaseUrl.trim().ifEmpty { UserPreferences.DEFAULT_RAW_BASE_URL },
                            illustrationQuality = quality,
                            useSongNameInFile = useSongName
                        )
                    )
                }
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
