package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.example.R
import com.example.data.model.CloudItem
import com.example.data.model.MediaType
import com.example.data.model.SortDirection
import com.example.data.model.SortField
import com.example.data.model.ViewMode
import com.example.data.preferences.TvSettingsState
import com.example.ui.components.AddMediaUrlDialog
import com.example.ui.components.ImageAndDocumentViewerDialog
import com.example.ui.components.ItemActionDialog
import com.example.ui.components.TextInputTvDialog
import com.example.ui.components.TvFileCard
import com.example.ui.components.TvFileListRow
import com.example.ui.strings.TvStrings
import com.example.ui.theme.LocalIsTvMode
import com.example.ui.theme.OeBoxPalette
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeFilesScreen(
    itemsState: UiState<List<CloudItem>>,
    settings: TvSettingsState,
    strings: TvStrings,
    onPlayVideo: (CloudItem) -> Unit,
    onPlayAudio: (CloudItem, List<CloudItem>) -> Unit,
    onOpenVaultTab: () -> Unit,
    onCreateFolder: (parentId: String, name: String) -> Unit,
    onAddMediaLink: (parentId: String, name: String, url: String) -> Unit,
    onRename: (String, String) -> Unit,
    onMoveRoot: (String) -> Unit,
    onCopy: (CloudItem) -> Unit,
    onToggleFavorite: (CloudItem) -> Unit,
    onToggleVault: (CloudItem) -> Unit,
    onDownload: (CloudItem) -> Unit,
    onDelete: (String) -> Unit,
    onSetViewMode: (ViewMode) -> Unit,
    onSetSort: (SortField, SortDirection) -> Unit
) {
    val isTv = LocalIsTvMode.current
    var currentFolderId by remember { mutableStateOf("root") }
    var currentFolderName by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showAddUrlDialog by remember { mutableStateOf(false) }
    var contextItem by remember { mutableStateOf<CloudItem?>(null) }
    var renameTarget by remember { mutableStateOf<CloudItem?>(null) }
    var viewerItem by remember { mutableStateOf<CloudItem?>(null) }

    BackHandler(enabled = currentFolderId != "root") {
        currentFolderId = "root"
        currentFolderName = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isTv) 32.dp else 16.dp, vertical = if (isTv) 20.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 16.dp else 12.dp)
    ) {
        when (itemsState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OeBoxPalette.CyanPrimary)
                }
            }

            is UiState.Error -> {
                Surface(
                    colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.ErrorCoral.copy(alpha = 0.16f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = itemsState.message,
                        color = OeBoxPalette.ErrorCoral,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }

            is UiState.Success -> {
                val allVisible = remember(itemsState.data) {
                    itemsState.data.filter { !it.vaulted }
                }
                val spotlightVideo = remember(allVisible) {
                    allVisible.firstOrNull { it.resolvedType == MediaType.VIDEO }
                }
                val allAudio = remember(allVisible) {
                    allVisible.filter { it.resolvedType == MediaType.AUDIO }
                }

                // Hero Banner (shown at root when not searching)
                if (currentFolderId == "root" && searchQuery.isBlank() && !favoritesOnly) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isTv) Modifier.height(175.dp) else Modifier.heightIn(min = 152.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(OeBoxPalette.SurfaceDark)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_cinema),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize().alpha(0.55f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            OeBoxPalette.ObsidianBg.copy(alpha = 0.94f),
                                            OeBoxPalette.ObsidianBg.copy(alpha = 0.55f)
                                        )
                                    )
                                )
                        )
                        if (isTv) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 28.dp, vertical = 18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = OeBoxPalette.EmeraldTertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = strings.adFreeBadge,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = OeBoxPalette.EmeraldTertiary
                                        )
                                    }
                                    Text(
                                        text = spotlightVideo?.name ?: strings.heroTitle,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = OeBoxPalette.TextPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = strings.heroSubtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OeBoxPalette.TextSecondary,
                                        maxLines = 2
                                    )
                                }
                                Spacer(modifier = Modifier.width(20.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (spotlightVideo != null) {
                                        Button(
                                            onClick = { onPlayVideo(spotlightVideo) },
                                            modifier = Modifier.testTag("hero_play_button"),
                                            colors = ButtonDefaults.colors(
                                                containerColor = OeBoxPalette.CyanPrimary,
                                                contentColor = Color(0xFF041B29),
                                                focusedContainerColor = Color.White,
                                                focusedContentColor = Color(0xFF041B29)
                                            )
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = strings.heroPlayNow)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.heroPlayNow)
                                        }
                                    }
                                    Button(
                                        onClick = { showAddUrlDialog = true },
                                        modifier = Modifier.testTag("hero_add_url_button"),
                                        colors = ButtonDefaults.colors(
                                            containerColor = OeBoxPalette.SurfaceVariantDark,
                                            contentColor = OeBoxPalette.TextPrimary
                                        )
                                    ) {
                                        Icon(Icons.Default.AddLink, contentDescription = strings.heroAddLink)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.heroAddLink)
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = OeBoxPalette.EmeraldTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.adFreeBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OeBoxPalette.EmeraldTertiary,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = spotlightVideo?.name ?: strings.heroTitle,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = OeBoxPalette.TextPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = strings.heroSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OeBoxPalette.TextSecondary,
                                    maxLines = 2
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (spotlightVideo != null) {
                                        Button(
                                            onClick = { onPlayVideo(spotlightVideo) },
                                            modifier = Modifier.testTag("hero_play_button"),
                                            colors = ButtonDefaults.colors(
                                                containerColor = OeBoxPalette.CyanPrimary,
                                                contentColor = Color(0xFF041B29)
                                            )
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = strings.heroPlayNow)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.heroPlayNow)
                                        }
                                    }
                                    Button(
                                        onClick = { showAddUrlDialog = true },
                                        modifier = Modifier.testTag("hero_add_url_button"),
                                        colors = ButtonDefaults.colors(
                                            containerColor = OeBoxPalette.SurfaceVariantDark,
                                            contentColor = OeBoxPalette.TextPrimary
                                        )
                                    ) {
                                        Icon(Icons.Default.AddLink, contentDescription = strings.heroAddLink)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.heroAddLink)
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Actions + Explorer Controls
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentFolderId != "root") {
                        item {
                            Button(
                                onClick = {
                                    currentFolderId = "root"
                                    currentFolderName = null
                                },
                                modifier = Modifier.testTag("back_to_root_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.rootFolder)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.rootFolder)
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = { showNewFolderDialog = true },
                            modifier = Modifier.testTag("new_folder_button"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.TextPrimary
                            )
                        ) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = strings.quickNewFolder, tint = OeBoxPalette.CyanPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.quickNewFolder)
                        }
                    }
                    item {
                        Button(
                            onClick = { showAddUrlDialog = true },
                            modifier = Modifier.testTag("quick_add_url_button"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.TextPrimary
                            )
                        ) {
                            Icon(Icons.Default.AddLink, contentDescription = strings.quickAddUrl, tint = OeBoxPalette.VioletSecondary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.quickAddUrl)
                        }
                    }
                    item {
                        FilterChip(
                            selected = favoritesOnly,
                            onClick = { favoritesOnly = !favoritesOnly },
                            modifier = Modifier.testTag("filter_favorites_chip")
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.quickFavorites)
                        }
                    }
                    item {
                        Button(
                            onClick = onOpenVaultTab,
                            modifier = Modifier.testTag("quick_vault_button"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.TextPrimary
                            )
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = strings.quickVault, tint = OeBoxPalette.EmeraldTertiary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.quickVault)
                        }
                    }
                    item {
                        Button(
                            onClick = {
                                val nextField = when (settings.sortField) {
                                    SortField.DATE -> SortField.NAME
                                    SortField.NAME -> SortField.SIZE
                                    SortField.SIZE -> SortField.DATE
                                }
                                onSetSort(nextField, settings.sortDirection)
                            },
                            modifier = Modifier.testTag("sort_cycle_button"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.TextPrimary
                            )
                        ) {
                            val sortLabel = when (settings.sortField) {
                                SortField.NAME -> strings.sortByName
                                SortField.DATE -> strings.sortByDate
                                SortField.SIZE -> strings.sortBySize
                            }
                            Text(sortLabel)
                        }
                    }
                    item {
                        Button(
                            onClick = {
                                val next = if (settings.viewMode == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID
                                onSetViewMode(next)
                            },
                            modifier = Modifier.testTag("view_mode_toggle_button"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.TextPrimary
                            )
                        ) {
                            Icon(
                                imageVector = if (settings.viewMode == ViewMode.GRID) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (settings.viewMode == ViewMode.GRID) strings.listView else strings.gridView)
                        }
                    }
                }

                // Folder Title + Search Box
                if (isTv) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentFolderName ?: strings.myFilesTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = OeBoxPalette.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { androidx.compose.material3.Text(strings.searchPlaceholder) },
                            leadingIcon = {
                                androidx.compose.material3.Icon(Icons.Default.Search, contentDescription = null, tint = OeBoxPalette.TextSecondary)
                            },
                            singleLine = true,
                            modifier = Modifier
                                .width(300.dp)
                                .testTag("files_search_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = OeBoxPalette.TextPrimary,
                                unfocusedTextColor = OeBoxPalette.TextPrimary,
                                focusedBorderColor = OeBoxPalette.CyanPrimary,
                                unfocusedBorderColor = OeBoxPalette.BorderSubtle
                            )
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = currentFolderName ?: strings.myFilesTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = OeBoxPalette.TextPrimary
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { androidx.compose.material3.Text(strings.searchPlaceholder) },
                            leadingIcon = {
                                androidx.compose.material3.Icon(Icons.Default.Search, contentDescription = null, tint = OeBoxPalette.TextSecondary)
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("files_search_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = OeBoxPalette.TextPrimary,
                                unfocusedTextColor = OeBoxPalette.TextPrimary,
                                focusedBorderColor = OeBoxPalette.CyanPrimary,
                                unfocusedBorderColor = OeBoxPalette.BorderSubtle
                            )
                        )
                    }
                }

                val filtered = remember(allVisible, currentFolderId, searchQuery, favoritesOnly, settings.sortField, settings.sortDirection) {
                    val base = allVisible.filter { item ->
                        val matchesFav = !favoritesOnly || item.favorite
                        val matchesQuery = searchQuery.isBlank() || item.name.contains(searchQuery, ignoreCase = true)
                        val matchesFolder = if (searchQuery.isNotBlank() || favoritesOnly) true else item.parentId == currentFolderId
                        matchesFav && matchesQuery && matchesFolder
                    }
                    val sorted = when (settings.sortField) {
                        SortField.NAME -> base.sortedBy { it.name.lowercase() }
                        SortField.SIZE -> base.sortedByDescending { it.sizeBytes }
                        SortField.DATE -> base.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
                    // Folders first
                    sorted.sortedBy { if (it.resolvedType == MediaType.FOLDER) 0 else 1 }
                }

                if (filtered.isEmpty()) {
                    Surface(
                        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.emptyFolder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = OeBoxPalette.TextSecondary,
                            modifier = Modifier.padding(28.dp)
                        )
                    }
                } else if (settings.viewMode == ViewMode.GRID) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isTv) 215.dp else 156.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            TvFileCard(
                                item = item,
                                onClick = {
                                    when (item.resolvedType) {
                                        MediaType.FOLDER -> {
                                            currentFolderId = item.id
                                            currentFolderName = item.name
                                        }
                                        MediaType.VIDEO -> onPlayVideo(item)
                                        MediaType.AUDIO -> onPlayAudio(item, allAudio)
                                        MediaType.IMAGE, MediaType.DOCUMENT -> viewerItem = item
                                    }
                                },
                                onLongClick = { contextItem = item },
                                onMoreClick = if (!isTv) ({ contextItem = item }) else null
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            TvFileListRow(
                                item = item,
                                onClick = {
                                    when (item.resolvedType) {
                                        MediaType.FOLDER -> {
                                            currentFolderId = item.id
                                            currentFolderName = item.name
                                        }
                                        MediaType.VIDEO -> onPlayVideo(item)
                                        MediaType.AUDIO -> onPlayAudio(item, allAudio)
                                        MediaType.IMAGE, MediaType.DOCUMENT -> viewerItem = item
                                    }
                                },
                                onLongClick = { contextItem = item },
                                onMoreClick = if (!isTv) ({ contextItem = item }) else null
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        TextInputTvDialog(
            title = strings.dialogNewFolderTitle,
            label = strings.dialogFolderNameHint,
            strings = strings,
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name -> onCreateFolder(currentFolderId, name) }
        )
    }

    if (showAddUrlDialog) {
        AddMediaUrlDialog(
            strings = strings,
            onDismiss = { showAddUrlDialog = false },
            onConfirm = { title, url -> onAddMediaLink(currentFolderId, title, url) }
        )
    }

    contextItem?.let { item ->
        ItemActionDialog(
            item = item,
            strings = strings,
            onDismiss = { contextItem = null },
            onPlayOrOpen = {
                when (item.resolvedType) {
                    MediaType.FOLDER -> {
                        currentFolderId = item.id
                        currentFolderName = item.name
                    }
                    MediaType.VIDEO -> onPlayVideo(item)
                    MediaType.AUDIO -> onPlayAudio(item, emptyList())
                    MediaType.IMAGE, MediaType.DOCUMENT -> viewerItem = item
                }
            },
            onToggleFavorite = { onToggleFavorite(item) },
            onDownload = { onDownload(item) },
            onRename = { renameTarget = item },
            onMoveRoot = { onMoveRoot(item.id) },
            onCopy = { onCopy(item) },
            onToggleVault = { onToggleVault(item) },
            onDelete = { onDelete(item.id) }
        )
    }

    renameTarget?.let { target ->
        TextInputTvDialog(
            title = strings.dialogRenameTitle,
            label = strings.dialogItemNameHint,
            initialValue = target.name,
            strings = strings,
            onDismiss = { renameTarget = null },
            onConfirm = { newName -> onRename(target.id, newName) }
        )
    }

    viewerItem?.let { item ->
        ImageAndDocumentViewerDialog(
            item = item,
            strings = strings,
            onDismiss = { viewerItem = null }
        )
    }
}
