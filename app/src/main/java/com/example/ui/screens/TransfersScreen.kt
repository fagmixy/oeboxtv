package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.example.data.model.TransferStatus
import com.example.data.model.TransferTask
import com.example.ui.components.formatBytes
import com.example.ui.strings.TvStrings
import com.example.ui.theme.LocalIsTvMode
import com.example.ui.theme.OeBoxPalette

@Composable
fun TransfersScreen(
    tasks: List<TransferTask>,
    strings: TvStrings,
    onPause: (String) -> Unit,
    onResumeOrRetry: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val isTv = LocalIsTvMode.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isTv) 32.dp else 16.dp, vertical = if (isTv) 20.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null, tint = OeBoxPalette.CyanPrimary, modifier = Modifier.size(32.dp))
            Column {
                Text(strings.transfersTitle, style = MaterialTheme.typography.headlineLarge, color = OeBoxPalette.TextPrimary)
                Text(strings.transfersSubtitle, style = MaterialTheme.typography.bodyMedium, color = OeBoxPalette.TextSecondary)
            }
        }

        if (tasks.isEmpty()) {
            Surface(
                colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.transfersEmpty,
                    style = MaterialTheme.typography.bodyLarge,
                    color = OeBoxPalette.TextSecondary,
                    modifier = Modifier.padding(28.dp)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    Surface(
                        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OeBoxPalette.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (task.status == TransferStatus.COMPLETED) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = OeBoxPalette.EmeraldTertiary)
                                } else {
                                    Text(
                                        text = "${task.progressPercent}% • ${formatBytes(task.speedBytesPerSec)}/s",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = OeBoxPalette.CyanPrimary
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (task.progressPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                color = if (task.status == TransferStatus.COMPLETED) OeBoxPalette.EmeraldTertiary else OeBoxPalette.CyanPrimary,
                                trackColor = OeBoxPalette.SurfaceVariantDark
                            )

                            val statusText = "${formatBytes(task.downloadedBytes)} / ${formatBytes(task.totalBytes)} • ${task.status.name}" +
                                (task.errorMessage?.let { " ($it)" } ?: "")
                            val statusColor = if (task.status == TransferStatus.FAILED) OeBoxPalette.ErrorCoral else OeBoxPalette.TextSecondary

                            if (isTv) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = statusColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (task.status == TransferStatus.DOWNLOADING || task.status == TransferStatus.QUEUED) {
                                            Button(
                                                onClick = { onPause(task.id) },
                                                modifier = Modifier.testTag("transfer_pause_${task.id}")
                                            ) {
                                                Icon(Icons.Default.Pause, contentDescription = strings.transferPause)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(strings.transferPause)
                                            }
                                        } else if (task.status == TransferStatus.PAUSED || task.status == TransferStatus.FAILED) {
                                            Button(
                                                onClick = { onResumeOrRetry(task.id) },
                                                modifier = Modifier.testTag("transfer_resume_${task.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (task.status == TransferStatus.FAILED) Icons.Default.Refresh else Icons.Default.PlayArrow,
                                                    contentDescription = strings.transferResume
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (task.status == TransferStatus.FAILED) strings.transferRetry else strings.transferResume)
                                            }
                                        }
                                        Button(
                                            onClick = { onRemove(task.id) },
                                            modifier = Modifier.testTag("transfer_remove_${task.id}"),
                                            colors = ButtonDefaults.colors(
                                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                                contentColor = OeBoxPalette.ErrorCoral
                                            )
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = strings.transferDelete)
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = statusColor
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (task.status == TransferStatus.DOWNLOADING || task.status == TransferStatus.QUEUED) {
                                            Button(
                                                onClick = { onPause(task.id) },
                                                modifier = Modifier.testTag("transfer_pause_${task.id}")
                                            ) {
                                                Icon(Icons.Default.Pause, contentDescription = strings.transferPause)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(strings.transferPause)
                                            }
                                        } else if (task.status == TransferStatus.PAUSED || task.status == TransferStatus.FAILED) {
                                            Button(
                                                onClick = { onResumeOrRetry(task.id) },
                                                modifier = Modifier.testTag("transfer_resume_${task.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (task.status == TransferStatus.FAILED) Icons.Default.Refresh else Icons.Default.PlayArrow,
                                                    contentDescription = strings.transferResume
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (task.status == TransferStatus.FAILED) strings.transferRetry else strings.transferResume)
                                            }
                                        }
                                        Button(
                                            onClick = { onRemove(task.id) },
                                            modifier = Modifier.testTag("transfer_remove_${task.id}"),
                                            colors = ButtonDefaults.colors(
                                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                                contentColor = OeBoxPalette.ErrorCoral
                                            )
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = strings.transferDelete)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
