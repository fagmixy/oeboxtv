package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.example.data.model.BoxComment
import com.example.data.model.CloudItem
import com.example.data.model.MediaType
import com.example.data.model.SharedBoxItem
import com.example.data.model.SharedLinkBox
import com.example.ui.components.CreateSharedBoxDialog
import com.example.ui.components.formatBytes
import com.example.ui.strings.TvStrings
import com.example.ui.theme.OeBoxPalette
import com.example.ui.viewmodel.UiState

@Composable
fun SharedLinksScreen(
    myBoxesState: UiState<List<SharedLinkBox>>,
    publicBoxesState: UiState<List<SharedLinkBox>>,
    selectedBox: SharedLinkBox?,
    boxItems: List<SharedBoxItem>,
    comments: List<BoxComment>,
    currentUserId: String,
    strings: TvStrings,
    onSelectBox: (SharedLinkBox) -> Unit,
    onJoinByCode: (String) -> Unit,
    onCreateBox: (title: String, desc: String) -> Unit,
    onPlaySharedItem: (CloudItem) -> Unit,
    onSaveSharedItem: (SharedBoxItem) -> Unit,
    onPostComment: (SharedLinkBox, String, String) -> Unit,
    onLikeComment: (boxId: String, commentId: String) -> Unit,
    onPinComment: (boxId: String, BoxComment) -> Unit
) {
    var joinCode by remember { mutableStateOf("") }
    var commentText by remember { mutableStateOf("") }
    var replyToId by remember { mutableStateOf("") }
    var showCreateBoxDialog by remember { mutableStateOf(false) }

    val myBoxes = (myBoxesState as? UiState.Success)?.data.orEmpty()
    val publicBoxes = (publicBoxesState as? UiState.Success)?.data.orEmpty()
    val activeBox = selectedBox ?: myBoxes.firstOrNull() ?: publicBoxes.firstOrNull()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Left Master Pane: Join / Create / Boxes List
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.sharedTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = OeBoxPalette.TextPrimary
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = joinCode,
                    onValueChange = { joinCode = it },
                    placeholder = { androidx.compose.material3.Text(strings.sharedJoinCodeHint) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("shared_join_code_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = OeBoxPalette.TextPrimary,
                        unfocusedTextColor = OeBoxPalette.TextPrimary,
                        focusedBorderColor = OeBoxPalette.CyanPrimary,
                        unfocusedBorderColor = OeBoxPalette.BorderSubtle
                    )
                )
                Button(
                    onClick = { onJoinByCode(joinCode); joinCode = "" },
                    enabled = joinCode.isNotBlank(),
                    modifier = Modifier.testTag("shared_join_button"),
                    colors = ButtonDefaults.colors(
                        containerColor = OeBoxPalette.CyanPrimary,
                        contentColor = Color(0xFF041B29)
                    )
                ) {
                    Text(strings.sharedJoinButton)
                }
            }

            Button(
                onClick = { showCreateBoxDialog = true },
                modifier = Modifier.fillMaxWidth().testTag("shared_create_box_button"),
                colors = ButtonDefaults.colors(
                    containerColor = OeBoxPalette.VioletContainer,
                    contentColor = OeBoxPalette.TextPrimary
                )
            ) {
                Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.sharedCreateButton)
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (myBoxes.isNotEmpty()) {
                    item {
                        Text(
                            text = strings.sharedMyBoxes,
                            style = MaterialTheme.typography.titleMedium,
                            color = OeBoxPalette.CyanPrimary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(myBoxes, key = { "my_${it.id}" }) { box ->
                        SharedBoxListCard(box = box, selected = activeBox?.id == box.id, onClick = { onSelectBox(box) })
                    }
                }
                if (publicBoxes.isNotEmpty()) {
                    item {
                        Text(
                            text = strings.sharedPublicBoxes,
                            style = MaterialTheme.typography.titleMedium,
                            color = OeBoxPalette.VioletSecondary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(publicBoxes, key = { "pub_${it.id}" }) { box ->
                        SharedBoxListCard(box = box, selected = activeBox?.id == box.id, onClick = { onSelectBox(box) })
                    }
                }
            }
        }

        // Right Detail Pane: Selected Box Files & Comments
        Surface(
            modifier = Modifier
                .weight(1.35f)
                .fillMaxHeight(),
            colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
            shape = RoundedCornerShape(20.dp)
        ) {
            if (activeBox == null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = OeBoxPalette.CyanPrimary, modifier = Modifier.size(48.dp))
                    Text(strings.sharedTitle, style = MaterialTheme.typography.titleLarge, color = OeBoxPalette.TextPrimary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(activeBox.title, style = MaterialTheme.typography.headlineMedium, color = OeBoxPalette.TextPrimary)
                                Text(activeBox.description, style = MaterialTheme.typography.bodyMedium, color = OeBoxPalette.TextSecondary)
                            }
                            Surface(
                                colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.CyanContainer),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(activeBox.shareCode, style = MaterialTheme.typography.labelLarge, color = OeBoxPalette.CyanPrimary)
                                    Icon(Icons.Default.Group, contentDescription = null, tint = OeBoxPalette.CyanPrimary, modifier = Modifier.size(16.dp))
                                    Text("${activeBox.memberUids.size}", style = MaterialTheme.typography.labelLarge, color = OeBoxPalette.TextPrimary)
                                }
                            }
                        }
                    }

                    items(boxItems, key = { it.id }) { sItem ->
                        Surface(
                            colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceVariantDark),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sItem.name, style = MaterialTheme.typography.titleMedium, color = OeBoxPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${sItem.mediaType} • ${formatBytes(sItem.sizeBytes)}", style = MaterialTheme.typography.labelMedium, color = OeBoxPalette.TextSecondary)
                                }
                                if (sItem.resolvedType == MediaType.VIDEO) {
                                    Button(
                                        onClick = {
                                            onPlaySharedItem(
                                                CloudItem(
                                                    id = sItem.id,
                                                    name = sItem.name,
                                                    mediaType = sItem.mediaType,
                                                    mimeType = sItem.mimeType,
                                                    streamUrl = sItem.streamUrl,
                                                    thumbnailUrl = sItem.thumbnailUrl,
                                                    durationMs = sItem.durationMs
                                                )
                                            )
                                        },
                                        modifier = Modifier.testTag("shared_play_${sItem.id}"),
                                        colors = ButtonDefaults.colors(
                                            containerColor = OeBoxPalette.CyanPrimary,
                                            contentColor = Color(0xFF041B29)
                                        )
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = strings.actionPlay)
                                    }
                                }
                                Button(
                                    onClick = { onSaveSharedItem(sItem) },
                                    modifier = Modifier.testTag("shared_save_${sItem.id}"),
                                    colors = ButtonDefaults.colors(
                                        containerColor = OeBoxPalette.SurfaceElevated,
                                        contentColor = OeBoxPalette.EmeraldTertiary
                                    )
                                ) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = strings.sharedSaveToFiles)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.sharedSaveToFiles)
                                }
                            }
                        }
                    }

                    // Comments Header & Input
                    item {
                        Row(
                            modifier = Modifier.padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Forum, contentDescription = null, tint = OeBoxPalette.VioletSecondary)
                            Text(strings.sharedComments, style = MaterialTheme.typography.titleLarge, color = OeBoxPalette.TextPrimary)
                        }
                    }

                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = commentText,
                                onValueChange = { commentText = it },
                                placeholder = { androidx.compose.material3.Text(strings.sharedCommentHint) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("shared_comment_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = OeBoxPalette.TextPrimary,
                                    unfocusedTextColor = OeBoxPalette.TextPrimary,
                                    focusedBorderColor = OeBoxPalette.CyanPrimary,
                                    unfocusedBorderColor = OeBoxPalette.BorderSubtle
                                )
                            )
                            Button(
                                onClick = {
                                    onPostComment(activeBox, commentText, replyToId)
                                    commentText = ""
                                    replyToId = ""
                                },
                                enabled = commentText.isNotBlank(),
                                modifier = Modifier.testTag("shared_post_comment_button"),
                                colors = ButtonDefaults.colors(
                                    containerColor = OeBoxPalette.CyanPrimary,
                                    contentColor = Color(0xFF041B29)
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.sharedPostComment)
                            }
                        }
                    }

                    items(comments.sortedByDescending { it.pinned }, key = { it.id }) { comment ->
                        Surface(
                            colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceVariantDark),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (comment.pinned) "📌 ${comment.authorName}" else comment.authorName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = OeBoxPalette.CyanPrimary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onLikeComment(activeBox.id, comment.id) },
                                            modifier = Modifier.testTag("comment_like_${comment.id}")
                                        ) {
                                            Icon(Icons.Default.ThumbUp, contentDescription = strings.sharedLike, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("${comment.likesCount}")
                                        }
                                        if (comment.authorId == currentUserId) {
                                            Button(
                                                onClick = { onPinComment(activeBox.id, comment) },
                                                modifier = Modifier.testTag("comment_pin_${comment.id}")
                                            ) {
                                                Icon(Icons.Default.PushPin, contentDescription = strings.sharedPin, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                                Text(comment.text, style = MaterialTheme.typography.bodyLarge, color = OeBoxPalette.TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateBoxDialog) {
        CreateSharedBoxDialog(
            strings = strings,
            onDismiss = { showCreateBoxDialog = false },
            onConfirm = { title, desc -> onCreateBox(title, desc) }
        )
    }
}

@Composable
private fun SharedBoxListCard(
    box: SharedLinkBox,
    selected: Boolean,
    onClick: () -> Unit
) {
    ListItem(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("shared_box_${box.id}"),
        colors = ListItemDefaults.colors(
            containerColor = OeBoxPalette.SurfaceDark,
            selectedContainerColor = OeBoxPalette.CyanContainer,
            focusedContainerColor = OeBoxPalette.SurfaceElevated
        ),
        border = ListItemDefaults.border(
            border = Border(BorderStroke(1.dp, OeBoxPalette.BorderSubtle)),
            focusedBorder = Border(BorderStroke(2.dp, OeBoxPalette.CyanPrimary))
        ),
        headlineContent = {
            Text(box.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = {
            Text("${box.shareCode} • ${box.memberUids.size} members", style = MaterialTheme.typography.labelMedium, color = OeBoxPalette.TextSecondary)
        }
    )
}
