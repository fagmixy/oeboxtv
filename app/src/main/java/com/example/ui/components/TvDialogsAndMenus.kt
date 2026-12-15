package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.example.data.model.CloudItem
import com.example.data.model.MediaType
import com.example.ui.strings.TvStrings
import com.example.ui.theme.LocalIsTvMode
import com.example.ui.theme.OeBoxPalette
import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000L
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

@Composable
fun mediaIconFor(type: MediaType) = when (type) {
    MediaType.FOLDER -> Icons.Default.Folder
    MediaType.VIDEO -> Icons.Default.Movie
    MediaType.AUDIO -> Icons.Default.AudioFile
    MediaType.IMAGE -> Icons.Default.Image
    MediaType.DOCUMENT -> Icons.Default.Description
}

@Composable
fun mediaTintFor(type: MediaType): Color = when (type) {
    MediaType.FOLDER -> OeBoxPalette.CyanPrimary
    MediaType.VIDEO -> OeBoxPalette.CyanPrimary
    MediaType.AUDIO -> OeBoxPalette.VioletSecondary
    MediaType.IMAGE -> OeBoxPalette.EmeraldTertiary
    MediaType.DOCUMENT -> OeBoxPalette.TextSecondary
}

@Composable
fun TvFileCard(
    item: CloudItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMoreClick: (() -> Unit)? = null
) {
    val isTv = LocalIsTvMode.current
    val type = item.resolvedType
    Card(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("file_card_${item.id}"),
        colors = CardDefaults.colors(
            containerColor = OeBoxPalette.SurfaceDark,
            focusedContainerColor = OeBoxPalette.SurfaceElevated
        ),
        border = CardDefaults.border(
            border = Border(BorderStroke(1.dp, OeBoxPalette.BorderSubtle)),
            focusedBorder = Border(BorderStroke(2.5.dp, OeBoxPalette.CyanPrimary))
        ),
        scale = CardDefaults.scale(focusedScale = 1.04f)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(OeBoxPalette.SurfaceVariantDark),
                contentAlignment = Alignment.Center
            ) {
                if (item.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, OeBoxPalette.ObsidianBg.copy(alpha = 0.75f))
                                )
                            )
                    )
                } else {
                    Icon(
                        imageVector = mediaIconFor(type),
                        contentDescription = item.name,
                        tint = mediaTintFor(type),
                        modifier = Modifier.size(48.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.favorite) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = OeBoxPalette.ErrorCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (item.offlineCached) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = OeBoxPalette.EmeraldTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (item.durationMs > 0L) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.ObsidianBg.copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = formatDuration(item.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = OeBoxPalette.TextPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 12.dp,
                        end = if (!isTv && onMoreClick != null) 4.dp else 12.dp,
                        top = 10.dp,
                        bottom = 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = OeBoxPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (type == MediaType.FOLDER) "Folder" else "${type.name} • ${formatBytes(item.sizeBytes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = OeBoxPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isTv && onMoreClick != null) {
                    IconButton(
                        onClick = onMoreClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("file_more_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = item.name,
                            tint = OeBoxPalette.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TvFileListRow(
    item: CloudItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMoreClick: (() -> Unit)? = null
) {
    val isTv = LocalIsTvMode.current
    val type = item.resolvedType
    ListItem(
        selected = false,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("file_row_${item.id}"),
        colors = ListItemDefaults.colors(
            containerColor = OeBoxPalette.SurfaceDark,
            focusedContainerColor = OeBoxPalette.SurfaceElevated
        ),
        border = ListItemDefaults.border(
            border = Border(BorderStroke(1.dp, OeBoxPalette.BorderSubtle)),
            focusedBorder = Border(BorderStroke(2.dp, OeBoxPalette.CyanPrimary))
        ),
        leadingContent = {
            Icon(
                imageVector = mediaIconFor(type),
                contentDescription = item.name,
                tint = mediaTintFor(type),
                modifier = Modifier.size(28.dp)
            )
        },
        headlineContent = {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                text = if (type == MediaType.FOLDER) "Folder" else "${type.name} • ${formatBytes(item.sizeBytes)}",
                style = MaterialTheme.typography.bodyMedium,
                color = OeBoxPalette.TextSecondary
            )
        },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.favorite) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = OeBoxPalette.ErrorCoral)
                }
                if (item.offlineCached) {
                    Icon(Icons.Default.CloudDone, contentDescription = null, tint = OeBoxPalette.EmeraldTertiary)
                }
                if (!isTv && onMoreClick != null) {
                    IconButton(
                        onClick = onMoreClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("file_more_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = item.name,
                            tint = OeBoxPalette.TextSecondary
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun ItemActionDialog(
    item: CloudItem,
    strings: TvStrings,
    onDismiss: () -> Unit,
    onPlayOrOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onRename: () -> Unit,
    onMoveRoot: () -> Unit,
    onCopy: () -> Unit,
    onToggleVault: () -> Unit,
    onDelete: () -> Unit
) {
    val isTv = LocalIsTvMode.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
            shape = RoundedCornerShape(20.dp),
            modifier = if (isTv) Modifier.widthIn(min = 380.dp, max = 480.dp) else Modifier.fillMaxWidth(0.95f).widthIn(max = 480.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = OeBoxPalette.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))

                ActionMenuButton(Icons.Default.PlayArrow, strings.actionPlay, "action_play") {
                    onDismiss(); onPlayOrOpen()
                }
                ActionMenuButton(
                    if (item.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    if (item.favorite) strings.actionUnfavorite else strings.actionFavorite,
                    "action_favorite"
                ) { onDismiss(); onToggleFavorite() }

                if (item.resolvedType != MediaType.FOLDER && item.streamUrl.startsWith("http")) {
                    ActionMenuButton(Icons.Default.Download, strings.actionDownload, "action_download") {
                        onDismiss(); onDownload()
                    }
                }
                ActionMenuButton(Icons.Default.DriveFileRenameOutline, strings.actionRename, "action_rename") {
                    onDismiss(); onRename()
                }
                if (item.parentId != "root") {
                    ActionMenuButton(Icons.Default.DriveFileMove, strings.actionMoveRoot, "action_move_root") {
                        onDismiss(); onMoveRoot()
                    }
                }
                if (item.resolvedType != MediaType.FOLDER) {
                    ActionMenuButton(Icons.Default.ContentCopy, strings.actionCopy, "action_copy") {
                        onDismiss(); onCopy()
                    }
                }
                ActionMenuButton(
                    if (item.vaulted) Icons.Default.LockOpen else Icons.Default.Lock,
                    if (item.vaulted) strings.actionRemoveVault else strings.actionMoveVault,
                    "action_vault"
                ) { onDismiss(); onToggleVault() }

                ActionMenuButton(
                    Icons.Default.Delete,
                    strings.actionDelete,
                    "action_delete",
                    tint = OeBoxPalette.ErrorCoral
                ) { onDismiss(); onDelete() }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().testTag("action_close"),
                    colors = ButtonDefaults.colors(
                        containerColor = OeBoxPalette.SurfaceVariantDark,
                        contentColor = OeBoxPalette.TextPrimary
                    )
                ) {
                    Text(strings.actionClose)
                }
            }
        }
    }
}

@Composable
private fun ActionMenuButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    tint: Color = OeBoxPalette.CyanPrimary,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(tag),
        colors = ButtonDefaults.colors(
            containerColor = OeBoxPalette.SurfaceVariantDark,
            contentColor = OeBoxPalette.TextPrimary,
            focusedContainerColor = OeBoxPalette.CyanPrimary,
            focusedContentColor = Color(0xFF041B29)
        )
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, modifier = Modifier.weight(1f))
    }
}

@Composable
fun TextInputTvDialog(
    title: String,
    label: String,
    initialValue: String = "",
    strings: TvStrings,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val isTv = LocalIsTvMode.current
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
            shape = RoundedCornerShape(20.dp),
            modifier = if (isTv) Modifier.widthIn(min = 420.dp, max = 540.dp) else Modifier.fillMaxWidth(0.95f).widthIn(max = 540.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = OeBoxPalette.TextPrimary)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { androidx.compose.material3.Text(label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tv_dialog_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = OeBoxPalette.TextPrimary,
                        unfocusedTextColor = OeBoxPalette.TextPrimary,
                        focusedBorderColor = OeBoxPalette.CyanPrimary,
                        unfocusedBorderColor = OeBoxPalette.BorderSubtle
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
                ) {
                    Button(onClick = onDismiss, modifier = Modifier.testTag("tv_dialog_cancel")) {
                        Text(strings.actionCancel)
                    }
                    Button(
                        onClick = { onConfirm(text); onDismiss() },
                        enabled = text.isNotBlank(),
                        modifier = Modifier.testTag("tv_dialog_confirm"),
                        colors = ButtonDefaults.colors(
                            containerColor = OeBoxPalette.CyanPrimary,
                            contentColor = Color(0xFF041B29)
                        )
                    ) {
                        Text(strings.actionConfirm)
                    }
                }
            }
        }
    }
}

@Composable
fun AddMediaUrlDialog(
    strings: TvStrings,
    onDismiss: () -> Unit,
    onConfirm: (title: String, url: String) -> Unit
) {
    val isTv = LocalIsTvMode.current
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
            shape = RoundedCornerShape(20.dp),
            modifier = if (isTv) Modifier.widthIn(min = 460.dp, max = 580.dp) else Modifier.fillMaxWidth(0.95f).widthIn(max = 580.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(strings.dialogAddUrlTitle, style = MaterialTheme.typography.titleLarge, color = OeBoxPalette.TextPrimary)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { androidx.compose.material3.Text(strings.dialogItemNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_url_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = OeBoxPalette.TextPrimary,
                        unfocusedTextColor = OeBoxPalette.TextPrimary,
                        focusedBorderColor = OeBoxPalette.CyanPrimary,
                        unfocusedBorderColor = OeBoxPalette.BorderSubtle
                    )
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { androidx.compose.material3.Text(strings.dialogUrlHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_url_link_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = OeBoxPalette.TextPrimary,
                        unfocusedTextColor = OeBoxPalette.TextPrimary,
                        focusedBorderColor = OeBoxPalette.CyanPrimary,
                        unfocusedBorderColor = OeBoxPalette.BorderSubtle
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
                ) {
                    Button(onClick = onDismiss) { Text(strings.actionCancel) }
                    Button(
                        onClick = { onConfirm(title, url); onDismiss() },
                        enabled = title.isNotBlank() && url.isNotBlank(),
                        modifier = Modifier.testTag("add_url_confirm"),
                        colors = ButtonDefaults.colors(
                            containerColor = OeBoxPalette.CyanPrimary,
                            contentColor = Color(0xFF041B29)
                        )
                    ) { Text(strings.actionConfirm) }
                }
            }
        }
    }
}

@Composable
fun CreateSharedBoxDialog(
    strings: TvStrings,
    onDismiss: () -> Unit,
    onConfirm: (title: String, desc: String) -> Unit
) {
    val isTv = LocalIsTvMode.current
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
            shape = RoundedCornerShape(20.dp),
            modifier = if (isTv) Modifier.widthIn(min = 460.dp, max = 560.dp) else Modifier.fillMaxWidth(0.95f).widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(strings.dialogNewBoxTitle, style = MaterialTheme.typography.titleLarge, color = OeBoxPalette.TextPrimary)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { androidx.compose.material3.Text(strings.dialogBoxTitleHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_box_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = OeBoxPalette.TextPrimary,
                        unfocusedTextColor = OeBoxPalette.TextPrimary,
                        focusedBorderColor = OeBoxPalette.CyanPrimary,
                        unfocusedBorderColor = OeBoxPalette.BorderSubtle
                    )
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { androidx.compose.material3.Text(strings.dialogBoxDescHint) },
                    modifier = Modifier.fillMaxWidth().testTag("new_box_desc_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = OeBoxPalette.TextPrimary,
                        unfocusedTextColor = OeBoxPalette.TextPrimary,
                        focusedBorderColor = OeBoxPalette.CyanPrimary,
                        unfocusedBorderColor = OeBoxPalette.BorderSubtle
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
                ) {
                    Button(onClick = onDismiss) { Text(strings.actionCancel) }
                    Button(
                        onClick = { onConfirm(title, desc); onDismiss() },
                        enabled = title.isNotBlank(),
                        modifier = Modifier.testTag("new_box_confirm"),
                        colors = ButtonDefaults.colors(
                            containerColor = OeBoxPalette.CyanPrimary,
                            contentColor = Color(0xFF041B29)
                        )
                    ) { Text(strings.actionConfirm) }
                }
            }
        }
    }
}

@Composable
fun ImageAndDocumentViewerDialog(
    item: CloudItem,
    strings: TvStrings,
    onDismiss: () -> Unit
) {
    val isTv = LocalIsTvMode.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
            shape = RoundedCornerShape(24.dp),
            modifier = if (isTv) Modifier.widthIn(min = 520.dp, max = 780.dp) else Modifier.fillMaxWidth(0.95f).widthIn(max = 780.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = OeBoxPalette.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = onDismiss, modifier = Modifier.testTag("viewer_close_button")) {
                        Text(strings.actionClose)
                    }
                }
                if (item.resolvedType == MediaType.IMAGE) {
                    AsyncImage(
                        model = item.streamUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(OeBoxPalette.ObsidianBg)
                    )
                } else {
                    Surface(
                        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceVariantDark),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "OEBox TV — Ad-Free Remote Guide",
                                style = MaterialTheme.typography.titleMedium,
                                color = OeBoxPalette.CyanPrimary
                            )
                            Text(
                                text = "• D-Pad Center / Enter: Play, Pause, or Open Menu\n" +
                                    "• Long-Press Center on any File: Full Context Actions (Download, Rename, Move, Copy, Vault)\n" +
                                    "• Video Player Left/Right: Seek -10s / +10s • Up/Down: Speed & Subtitle Drawer\n" +
                                    "• Source URL: ${item.streamUrl}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = OeBoxPalette.TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
