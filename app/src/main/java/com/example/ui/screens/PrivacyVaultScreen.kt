package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.example.R
import com.example.data.model.CloudItem
import com.example.data.model.MediaType
import com.example.data.preferences.TvSettingsState
import com.example.ui.components.ImageAndDocumentViewerDialog
import com.example.ui.components.ItemActionDialog
import com.example.ui.components.TvFileCard
import com.example.ui.strings.TvStrings
import com.example.ui.theme.LocalIsTvMode
import com.example.ui.theme.OeBoxPalette
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacyVaultScreen(
    itemsState: UiState<List<CloudItem>>,
    settings: TvSettingsState,
    isUnlocked: Boolean,
    strings: TvStrings,
    onCreatePin: (String) -> Unit,
    onVerifyPin: (String, (Boolean) -> Unit) -> Unit,
    onLockVault: () -> Unit,
    onResetPin: () -> Unit,
    onPlayVideo: (CloudItem) -> Unit,
    onPlayAudio: (CloudItem, List<CloudItem>) -> Unit,
    onToggleFavorite: (CloudItem) -> Unit,
    onRemoveFromVault: (CloudItem) -> Unit,
    onDelete: (String) -> Unit
) {
    val isTv = LocalIsTvMode.current
    var pinBuffer by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var contextItem by remember { mutableStateOf<CloudItem?>(null) }
    var viewerItem by remember { mutableStateOf<CloudItem?>(null) }

    val vaultedItems = ((itemsState as? UiState.Success)?.data.orEmpty()).filter { it.vaulted }

    val handleKeyPress: (String) -> Unit = { key ->
        pinError = false
        when (key) {
            "C" -> pinBuffer = pinBuffer.dropLast(1)
            "OK" -> {
                if (pinBuffer.length == 4) {
                    if (!settings.hasVaultPin) {
                        onCreatePin(pinBuffer)
                        pinBuffer = ""
                    } else {
                        onVerifyPin(pinBuffer) { ok ->
                            if (!ok) pinError = true
                            pinBuffer = ""
                        }
                    }
                }
            }
            else -> {
                if (pinBuffer.length < 4) {
                    pinBuffer += key
                    if (pinBuffer.length == 4) {
                        if (!settings.hasVaultPin) {
                            onCreatePin(pinBuffer)
                            pinBuffer = ""
                        } else {
                            onVerifyPin(pinBuffer) { ok ->
                                if (!ok) pinError = true
                                pinBuffer = ""
                            }
                        }
                    }
                }
            }
        }
    }

    if (!isUnlocked) {
        if (isTv) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 48.dp, vertical = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VaultPinHeader(
                    shieldSize = 210.dp,
                    hasVaultPin = settings.hasVaultPin,
                    pinBuffer = pinBuffer,
                    pinError = pinError,
                    strings = strings,
                    modifier = Modifier.weight(1f)
                )

                VaultPinKeypad(
                    keyWidth = 96.dp,
                    keyHeight = 62.dp,
                    onKeyPress = handleKeyPress,
                    modifier = Modifier.weight(0.9f)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                VaultPinHeader(
                    shieldSize = 112.dp,
                    hasVaultPin = settings.hasVaultPin,
                    pinBuffer = pinBuffer,
                    pinError = pinError,
                    strings = strings,
                    modifier = Modifier.fillMaxWidth()
                )

                VaultPinKeypad(
                    keyWidth = 76.dp,
                    keyHeight = 54.dp,
                    onKeyPress = handleKeyPress,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isTv) 32.dp else 16.dp, vertical = if (isTv) 20.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isTv) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.vaultTitle, style = MaterialTheme.typography.headlineLarge, color = OeBoxPalette.EmeraldTertiary)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = onLockVault, modifier = Modifier.testTag("vault_lock_button")) {
                            Icon(Icons.Default.Lock, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.vaultTitle)
                        }
                        Button(
                            onClick = onResetPin,
                            modifier = Modifier.testTag("vault_reset_pin_button"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.TextPrimary
                            )
                        ) {
                            Icon(Icons.Default.LockReset, contentDescription = strings.vaultResetPin)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.vaultResetPin)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(strings.vaultTitle, style = MaterialTheme.typography.headlineMedium, color = OeBoxPalette.EmeraldTertiary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(onClick = onLockVault, modifier = Modifier.testTag("vault_lock_button")) {
                            Icon(Icons.Default.Lock, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.vaultTitle)
                        }
                        Button(
                            onClick = onResetPin,
                            modifier = Modifier.testTag("vault_reset_pin_button"),
                            colors = ButtonDefaults.colors(
                                containerColor = OeBoxPalette.SurfaceVariantDark,
                                contentColor = OeBoxPalette.TextPrimary
                            )
                        ) {
                            Icon(Icons.Default.LockReset, contentDescription = strings.vaultResetPin)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.vaultResetPin)
                        }
                    }
                }
            }

            if (vaultedItems.isEmpty()) {
                Surface(
                    colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.vaultEmpty, style = MaterialTheme.typography.bodyLarge, color = OeBoxPalette.TextSecondary, modifier = Modifier.padding(24.dp))
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(if (isTv) 215.dp else 156.dp),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(vaultedItems, key = { it.id }) { item ->
                        TvFileCard(
                            item = item,
                            onClick = {
                                when (item.resolvedType) {
                                    MediaType.VIDEO -> onPlayVideo(item)
                                    MediaType.AUDIO -> onPlayAudio(item, vaultedItems.filter { it.resolvedType == MediaType.AUDIO })
                                    MediaType.IMAGE, MediaType.DOCUMENT -> viewerItem = item
                                    MediaType.FOLDER -> Unit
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

    contextItem?.let { item ->
        ItemActionDialog(
            item = item,
            strings = strings,
            onDismiss = { contextItem = null },
            onPlayOrOpen = {
                when (item.resolvedType) {
                    MediaType.VIDEO -> onPlayVideo(item)
                    MediaType.AUDIO -> onPlayAudio(item, emptyList())
                    MediaType.IMAGE, MediaType.DOCUMENT -> viewerItem = item
                    MediaType.FOLDER -> Unit
                }
            },
            onToggleFavorite = { onToggleFavorite(item) },
            onDownload = {},
            onRename = {},
            onMoveRoot = {},
            onCopy = {},
            onToggleVault = { onRemoveFromVault(item) },
            onDelete = { onDelete(item.id) }
        )
    }

    viewerItem?.let { item ->
        ImageAndDocumentViewerDialog(item = item, strings = strings, onDismiss = { viewerItem = null })
    }
}

@Composable
private fun VaultPinHeader(
    shieldSize: Dp,
    hasVaultPin: Boolean,
    pinBuffer: String,
    pinError: Boolean,
    strings: TvStrings,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_vault_shield),
            contentDescription = strings.vaultTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(shieldSize)
                .clip(RoundedCornerShape(24.dp))
        )
        Text(
            text = if (hasVaultPin) strings.vaultEnterPinTitle else strings.vaultSetupTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = OeBoxPalette.TextPrimary
        )
        Text(
            text = strings.vaultPinHint,
            style = MaterialTheme.typography.bodyMedium,
            color = OeBoxPalette.TextSecondary
        )
        Text(
            text = "● ".repeat(pinBuffer.length) + "○ ".repeat((4 - pinBuffer.length).coerceAtLeast(0)),
            style = MaterialTheme.typography.headlineLarge,
            color = if (pinError) OeBoxPalette.ErrorCoral else OeBoxPalette.EmeraldTertiary
        )
        if (pinError) {
            Text(strings.vaultWrongPin, color = OeBoxPalette.ErrorCoral, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun VaultPinKeypad(
    keyWidth: Dp,
    keyHeight: Dp,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("C", "0", "OK")
            )
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { key ->
                        Button(
                            onClick = { onKeyPress(key) },
                            modifier = Modifier.size(width = keyWidth, height = keyHeight).testTag("vault_key_$key"),
                            colors = ButtonDefaults.colors(
                                containerColor = if (key == "OK") OeBoxPalette.EmeraldTertiary else OeBoxPalette.SurfaceVariantDark,
                                contentColor = if (key == "OK") Color(0xFF052E1E) else OeBoxPalette.TextPrimary
                            )
                        ) {
                            if (key == "C") {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace")
                            } else {
                                Text(key, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
