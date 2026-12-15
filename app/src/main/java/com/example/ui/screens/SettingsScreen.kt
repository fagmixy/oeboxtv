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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.example.data.model.InterfaceMode
import com.example.data.model.SubtitleLanguage
import com.example.data.model.UserProfile
import com.example.data.preferences.TvSettingsState
import com.example.ui.components.formatBytes
import com.example.ui.strings.TvStrings
import com.example.ui.theme.LocalIsTvMode
import com.example.ui.theme.OeBoxPalette

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: UserProfile?,
    userEmail: String,
    settings: TvSettingsState,
    subtitleLanguages: List<SubtitleLanguage>,
    strings: TvStrings,
    onSetLanguage: (String) -> Unit,
    onSetInterfaceMode: (InterfaceMode) -> Unit,
    onSetSubtitleIso: (String) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSignOut: () -> Unit
) {
    val isTv = LocalIsTvMode.current
    val horizontalPad = if (isTv) 32.dp else 16.dp
    val cardPad = if (isTv) 22.dp else 16.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPad, vertical = if (isTv) 20.dp else 12.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isTv) {
            item {
                Text(strings.settingsTitle, style = MaterialTheme.typography.headlineLarge, color = OeBoxPalette.TextPrimary)
            }
        }

        // Account & Sign Out
        item {
            Surface(
                colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isTv) {
                    Row(
                        modifier = Modifier.padding(cardPad),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = OeBoxPalette.CyanPrimary)
                            Column {
                                Text(strings.settingsAccount, style = MaterialTheme.typography.labelLarge, color = OeBoxPalette.TextSecondary)
                                Text(profile?.displayName?.ifBlank { "OEBox TV" } ?: "OEBox TV", style = MaterialTheme.typography.titleLarge, color = OeBoxPalette.TextPrimary)
                                Text(userEmail, style = MaterialTheme.typography.bodyMedium, color = OeBoxPalette.TextSecondary)
                            }
                        }
                        SignOutButton(strings = strings, onSignOut = onSignOut)
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(cardPad),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = OeBoxPalette.CyanPrimary)
                            Column {
                                Text(strings.settingsAccount, style = MaterialTheme.typography.labelLarge, color = OeBoxPalette.TextSecondary)
                                Text(profile?.displayName?.ifBlank { "OEBox TV" } ?: "OEBox TV", style = MaterialTheme.typography.titleLarge, color = OeBoxPalette.TextPrimary)
                                Text(userEmail, style = MaterialTheme.typography.bodyMedium, color = OeBoxPalette.TextSecondary)
                            }
                        }
                        SignOutButton(
                            strings = strings,
                            onSignOut = onSignOut,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Interface Mode Switcher (Auto / TV / Phone)
        item {
            Surface(
                colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Devices, contentDescription = null, tint = OeBoxPalette.CyanPrimary)
                        Text(strings.settingsDisplayMode, style = MaterialTheme.typography.titleMedium, color = OeBoxPalette.TextPrimary)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = settings.interfaceMode == InterfaceMode.AUTO,
                            onClick = { onSetInterfaceMode(InterfaceMode.AUTO) },
                            modifier = Modifier.testTag("settings_mode_auto")
                        ) { Text(strings.modeAuto) }
                        FilterChip(
                            selected = settings.interfaceMode == InterfaceMode.TV,
                            onClick = { onSetInterfaceMode(InterfaceMode.TV) },
                            modifier = Modifier.testTag("settings_mode_tv")
                        ) { Text(strings.modeTv) }
                        FilterChip(
                            selected = settings.interfaceMode == InterfaceMode.PHONE,
                            onClick = { onSetInterfaceMode(InterfaceMode.PHONE) },
                            modifier = Modifier.testTag("settings_mode_phone")
                        ) { Text(strings.modePhone) }
                    }
                }
            }
        }

        // Storage Card (20TB Unlocked)
        item {
            val used = profile?.storageUsedBytes ?: 0L
            Surface(
                colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudDone, contentDescription = null, tint = OeBoxPalette.EmeraldTertiary)
                        Text(strings.settingsStorage, style = MaterialTheme.typography.titleMedium, color = OeBoxPalette.TextPrimary)
                    }
                    LinearProgressIndicator(
                        progress = { 0.04f },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = OeBoxPalette.EmeraldTertiary,
                        trackColor = OeBoxPalette.SurfaceVariantDark
                    )
                    Text("${formatBytes(used)} / 20 TB", style = MaterialTheme.typography.labelLarge, color = OeBoxPalette.TextSecondary)
                }
            }
        }

        // Language Switcher
        item {
            Surface(
                colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = OeBoxPalette.CyanPrimary)
                        Text(strings.settingsLanguage, style = MaterialTheme.typography.titleMedium, color = OeBoxPalette.TextPrimary)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = settings.languageCode == "ar",
                            onClick = { onSetLanguage("ar") },
                            modifier = Modifier.testTag("settings_lang_ar")
                        ) { Text("العربية (RTL)") }
                        FilterChip(
                            selected = settings.languageCode == "en",
                            onClick = { onSetLanguage("en") },
                            modifier = Modifier.testTag("settings_lang_en")
                        ) { Text("English (LTR)") }
                    }
                }
            }
        }

        // Subtitle Language Picker
        item {
            Surface(
                colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Subtitles, contentDescription = null, tint = OeBoxPalette.VioletSecondary)
                        Text(strings.settingsSubtitleLang, style = MaterialTheme.typography.titleMedium, color = OeBoxPalette.TextPrimary)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(subtitleLanguages, key = { it.iso639 }) { lang ->
                            FilterChip(
                                selected = settings.subtitleIso == lang.iso639,
                                onClick = { onSetSubtitleIso(lang.iso639) },
                                modifier = Modifier.testTag("subtitle_lang_${lang.iso639}")
                            ) {
                                Text(lang.languageName)
                            }
                        }
                    }
                }
            }
        }

        // Default Playback Speed
        item {
            Surface(
                colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(cardPad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Speed, contentDescription = null, tint = OeBoxPalette.CyanPrimary)
                        Text(strings.settingsPlaybackSpeed, style = MaterialTheme.typography.titleMedium, color = OeBoxPalette.TextPrimary)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                            FilterChip(
                                selected = settings.defaultPlaybackSpeed == speed,
                                onClick = { onSetPlaybackSpeed(speed) },
                                modifier = Modifier.testTag("speed_chip_$speed")
                            ) { Text("${speed}x") }
                        }
                    }
                }
            }
        }

        // About Ad-Free Edition
        item {
            Surface(
                colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(cardPad), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = OeBoxPalette.EmeraldTertiary)
                    Column {
                        Text(strings.settingsAbout, style = MaterialTheme.typography.titleMedium, color = OeBoxPalette.TextPrimary)
                        Text(strings.settingsAboutDesc, style = MaterialTheme.typography.bodyMedium, color = OeBoxPalette.TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SignOutButton(
    strings: TvStrings,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onSignOut,
        modifier = modifier.testTag("settings_sign_out_button"),
        colors = ButtonDefaults.colors(
            containerColor = OeBoxPalette.ErrorCoral,
            contentColor = Color(0xFF3B0A0A)
        )
    ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.settingsSignOut)
        Spacer(modifier = Modifier.width(8.dp))
        Text(strings.settingsSignOut)
    }
}
