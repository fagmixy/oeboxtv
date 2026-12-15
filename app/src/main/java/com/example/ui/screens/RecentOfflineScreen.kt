package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.model.CloudItem
import com.example.data.model.MediaType
import com.example.data.preferences.TvSettingsState
import com.example.ui.components.ImageAndDocumentViewerDialog
import com.example.ui.components.TvFileCard
import com.example.ui.strings.TvStrings
import com.example.ui.theme.LocalIsTvMode
import com.example.ui.theme.OeBoxPalette
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecentOfflineScreen(
    itemsState: UiState<List<CloudItem>>,
    settings: TvSettingsState,
    strings: TvStrings,
    onPlayVideo: (CloudItem) -> Unit,
    onPlayAudio: (CloudItem, List<CloudItem>) -> Unit,
    onToggleHideRecent: (Boolean) -> Unit,
    onClearRecent: (List<CloudItem>) -> Unit
) {
    val isTv = LocalIsTvMode.current
    var viewerItem by remember { mutableStateOf<CloudItem?>(null) }

    val allItems = (itemsState as? UiState.Success)?.data.orEmpty().filter { !it.vaulted }
    val recents = remember(allItems) {
        allItems.filter { it.lastOpenedAtMs > 0L }.sortedByDescending { it.lastOpenedAtMs }
    }
    val offlineItems = remember(allItems) {
        allItems.filter { it.offlineCached }
    }
    val allAudio = remember(allItems) {
        allItems.filter { it.resolvedType == MediaType.AUDIO }
    }

    val cardWidth = if (isTv) 260.dp else 196.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isTv) 32.dp else 16.dp, vertical = if (isTv) 20.dp else 12.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 20.dp else 14.dp)
    ) {
        item {
            if (isTv) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.recentTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = OeBoxPalette.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { onToggleHideRecent(!settings.recentHidden) },
                            modifier = Modifier.testTag("recent_hide_toggle"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.TextPrimary
                            )
                        ) {
                            Icon(
                                imageVector = if (settings.recentHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = strings.recentHideToggle
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.recentHideToggle)
                        }
                        Button(
                            onClick = { onClearRecent(recents) },
                            enabled = recents.isNotEmpty(),
                            modifier = Modifier.testTag("recent_clear_button"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.ErrorCoral
                            )
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = strings.recentClearAll)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.recentClearAll)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.recentTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = OeBoxPalette.TextPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onToggleHideRecent(!settings.recentHidden) },
                            modifier = Modifier.testTag("recent_hide_toggle"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.TextPrimary
                            )
                        ) {
                            Icon(
                                imageVector = if (settings.recentHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = strings.recentHideToggle
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.recentHideToggle)
                        }
                        Button(
                            onClick = { onClearRecent(recents) },
                            enabled = recents.isNotEmpty(),
                            modifier = Modifier.testTag("recent_clear_button"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.ErrorCoral
                            )
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = strings.recentClearAll)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.recentClearAll)
                        }
                    }
                }
            }
        }

        if (settings.recentHidden) {
            item {
                Surface(
                    colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.recentHiddenMsg,
                        style = MaterialTheme.typography.bodyLarge,
                        color = OeBoxPalette.TextSecondary,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else if (recents.isEmpty()) {
            item {
                Surface(
                    colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.emptyFolder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = OeBoxPalette.TextSecondary,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recents, key = { it.id }) { item ->
                        TvFileCard(
                            item = item,
                            modifier = Modifier.width(cardWidth),
                            onClick = {
                                when (item.resolvedType) {
                                    MediaType.VIDEO -> onPlayVideo(item)
                                    MediaType.AUDIO -> onPlayAudio(item, allAudio)
                                    MediaType.IMAGE, MediaType.DOCUMENT -> viewerItem = item
                                    MediaType.FOLDER -> Unit
                                }
                            },
                            onLongClick = {}
                        )
                    }
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CloudDone, contentDescription = null, tint = OeBoxPalette.EmeraldTertiary)
                Text(
                    text = strings.offlineSection,
                    style = MaterialTheme.typography.headlineMedium,
                    color = OeBoxPalette.TextPrimary
                )
            }
        }

        if (offlineItems.isEmpty()) {
            item {
                Surface(
                    colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.transfersEmpty,
                        style = MaterialTheme.typography.bodyLarge,
                        color = OeBoxPalette.TextSecondary,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(offlineItems, key = { it.id }) { item ->
                        TvFileCard(
                            item = item,
                            modifier = Modifier.width(cardWidth),
                            onClick = {
                                when (item.resolvedType) {
                                    MediaType.VIDEO -> onPlayVideo(item)
                                    MediaType.AUDIO -> onPlayAudio(item, allAudio)
                                    MediaType.IMAGE, MediaType.DOCUMENT -> viewerItem = item
                                    MediaType.FOLDER -> Unit
                                }
                            },
                            onLongClick = {}
                        )
                    }
                }
            }
        }
    }

    viewerItem?.let { item ->
        ImageAndDocumentViewerDialog(item = item, strings = strings, onDismiss = { viewerItem = null })
    }
}
