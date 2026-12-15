package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.ui.theme.LocalIsTvMode
import com.example.ui.theme.OeBoxPalette
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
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
    val isTv = LocalIsTvMode.current
    var joinCode by remember { mutableStateOf("") }
    var commentText by remember { mutableStateOf("") }
    var replyToId by remember { mutableStateOf("") }
    var showCreateBoxDialog by remember { mutableStateOf(false) }
    var showPhoneDetail by remember { mutableStateOf(false) }

    val myBoxes = (myBoxesState as? UiState.Success)?.data.orEmpty()
    val publicBoxes = (publicBoxesState as? UiState.Success)?.data.orEmpty()
    val activeBox = selectedBox ?: myBoxes.firstOrNull() ?: publicBoxes.firstOrNull()

    BackHandler(enabled = !isTv && showPhoneDetail) {
        showPhoneDetail = false
    }

    if (isTv) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            SharedMasterListPane(
                myBoxes = myBoxes,
                publicBoxes = publicBoxes,
                activeBox = activeBox,
                joinCode = joinCode,
                onJoinCodeChange = { joinCode = it },
                onJoinByCode = {
                    onJoinByCode(joinCode)
                    joinCode = ""
                },
                onOpenCreateBox = { showCreateBoxDialog = true },
                onSelectBox = onSelectBox,
                strings = strings,
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
            )

            SharedDetailPane(
                activeBox = activeBox,
                boxItems = boxItems,
                comments = comments,
                currentUserId = currentUserId,
                commentText = commentText,
                onCommentTextChange = { commentText = it },
                onPostComment = { box ->
                    onPostComment(box, commentText, replyToId)
                    commentText = ""
                    replyToId = ""
                },
                onPlaySharedItem = onPlaySharedItem,
                onSaveSharedItem = onSaveSharedItem,
                onLikeComment = onLikeComment,
                onPinComment = onPinComment,
                strings = strings,
                showBackButton = false,
                onBackToList = {},
                modifier = Modifier
                    .weight(1.35f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (showPhoneDetail && activeBox != null) {
                SharedDetailPane(
                    activeBox = activeBox,
                    boxItems = boxItems,
                    comments = comments,
                    currentUserId = currentUserId,
                    commentText = commentText,
                    onCommentTextChange = { commentText = it },
                    onPostComment = { box ->
                        onPostComment(box, commentText, replyToId)
                        commentText = ""
                        replyToId = ""
                    },
                    onPlaySharedItem = onPlaySharedItem,
                    onSaveSharedItem = onSaveSharedItem,
                    onLikeComment = onLikeComment,
                    onPinComment = onPinComment,
                    strings = strings,
                    showBackButton = true,
                    onBackToList = { showPhoneDetail = false },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                SharedMasterListPane(
                    myBoxes = myBoxes,
                    publicBoxes = publicBoxes,
                    activeBox = activeBox,
                    joinCode = joinCode,
                    onJoinCodeChange = { joinCode = it },
                    onJoinByCode = {
                        onJoinByCode(joinCode)
                        joinCode = ""
                        showPhoneDetail = true
                    },
                    onOpenCreateBox = { showCreateBoxDialog = true },
                    onSelectBox = { box ->
                        onSelectBox(box)
                        showPhoneDetail = true
                    },
                    strings = strings,
                    modifier = Modifier.fillMaxSize()
                )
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
private fun SharedMasterListPane(
    myBoxes: List<SharedLinkBox>,
    publicBoxes: List<SharedLinkBox>,
    activeBox: SharedLinkBox?,
    joinCode: String,
    onJoinCodeChange: (String) -> Unit,
    onJoinByCode: () -> Unit,
    onOpenCreateBox: () -> Unit,
    onSelectBox: (SharedLinkBox) -> Unit,
    strings: TvStrings,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvMode.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isTv) {
            Text(
                text = strings.sharedTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = OeBoxPalette.TextPrimary
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = joinCode,
                onValueChange = onJoinCodeChange,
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
                onClick = onJoinByCode,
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
            onClick = onOpenCreateBox,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SharedDetailPane(
    activeBox: SharedLinkBox?,
    boxItems: List<SharedBoxItem>,
    comments: List<BoxComment>,
    currentUserId: String,
    commentText: String,
    onCommentTextChange: (String) -> Unit,
    onPostComment: (SharedLinkBox) -> Unit,
    onPlaySharedItem: (CloudItem) -> Unit,
    onSaveSharedItem: (SharedBoxItem) -> Unit,
    onLikeComment: (boxId: String, commentId: String) -> Unit,
    onPinComment: (boxId: String, BoxComment) -> Unit,
    strings: TvStrings,
    showBackButton: Boolean,
    onBackToList: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvMode.current
    Surface(
        modifier = modifier,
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
                modifier = Modifier.fillMaxSize().padding(if (isTv) 24.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (showBackButton) {
                    item {
                        Button(
                            onClick = onBackToList,
                            modifier = Modifier.testTag("shared_back_to_list"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.TextPrimary
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.sharedTitle)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.sharedTitle)
                        }
                    }
                }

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
                        Spacer(modifier = Modifier.width(8.dp))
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
                        if (isTv) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sItem.name, style = MaterialTheme.typography.titleMedium, color = OeBoxPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${sItem.mediaType} • ${formatBytes(sItem.sizeBytes)}", style = MaterialTheme.typography.labelMedium, color = OeBoxPalette.TextSecondary)
                                }
                                SharedItemActions(
                                    sItem = sItem,
                                    strings = strings,
                                    onPlaySharedItem = onPlaySharedItem,
                                    onSaveSharedItem = onSaveSharedItem
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column {
                                    Text(sItem.name, style = MaterialTheme.typography.titleMedium, color = OeBoxPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${sItem.mediaType} • ${formatBytes(sItem.sizeBytes)}", style = MaterialTheme.typography.labelMedium, color = OeBoxPalette.TextSecondary)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SharedItemActions(
                                        sItem = sItem,
                                        strings = strings,
                                        onPlaySharedItem = onPlaySharedItem,
                                        onSaveSharedItem = onSaveSharedItem
                                    )
                                }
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
                            onValueChange = onCommentTextChange,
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
                            onClick = { onPostComment(activeBox) },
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

@Composable
private fun SharedItemActions(
    sItem: SharedBoxItem,
    strings: TvStrings,
    onPlaySharedItem: (CloudItem) -> Unit,
    onSaveSharedItem: (SharedBoxItem) -> Unit
) {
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
