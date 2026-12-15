package com.example

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.ModalNavigationDrawer
import androidx.tv.material3.NavigationDrawerItem
import androidx.tv.material3.NavigationDrawerItemDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import androidx.tv.material3.rememberDrawerState
import com.example.data.model.CloudItem
import com.example.data.model.InterfaceMode
import com.example.data.preferences.TvPreferencesStore
import com.example.data.preferences.TvSettingsState
import com.example.data.repository.OeBoxRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.player.Media3VideoPlayerScreen
import com.example.ui.screens.HomeFilesScreen
import com.example.ui.screens.MusicLoungeScreen
import com.example.ui.screens.PrivacyVaultScreen
import com.example.ui.screens.RecentOfflineScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SharedLinksScreen
import com.example.ui.screens.TransfersScreen
import com.example.ui.strings.TvStrings
import com.example.ui.strings.tvStringsFor
import com.example.ui.theme.LocalIsTvMode
import com.example.ui.theme.OeBoxPalette
import com.example.ui.theme.OeBoxTvTheme
import com.example.ui.viewmodel.OeBoxViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
enum class TvDestination {
    HOME, RECENT, SHARED, TRANSFERS, MUSIC, VAULT, SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OeBoxTvAppRoot()
        }
    }
}

private fun resolveIsTvMode(
    context: Context,
    mode: InterfaceMode,
    uiModeFlags: Int
): Boolean {
    return when (mode) {
        InterfaceMode.TV -> true
        InterfaceMode.PHONE -> false
        InterfaceMode.AUTO -> {
            val isTvConfig = (uiModeFlags and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
            val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
            val isTvManager = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
            val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
            isTvConfig || isTvManager || hasLeanback
        }
    }
}

@Composable
fun OeBoxTvAppRoot() {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val prefs = remember(context) { TvPreferencesStore(context.applicationContext) }
    val preAuthSettings by prefs.settingsFlow.collectAsStateWithLifecycle(
        initialValue = TvSettingsState()
    )
    val isTv = remember(context, preAuthSettings.interfaceMode, configuration.uiMode) {
        resolveIsTvMode(context, preAuthSettings.interfaceMode, configuration.uiMode)
    }

    val coroutineScope = rememberCoroutineScope()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    OeBoxTvTheme(
        isArabic = preAuthSettings.languageCode == "ar",
        isTv = isTv
    ) {
        val strings = remember(preAuthSettings.languageCode) {
            tvStringsFor(preAuthSettings.languageCode)
        }
        val user = currentUser
        if (user == null) {
            AuthScreen(
                strings = strings,
                onToggleLanguage = {
                    val next = if (preAuthSettings.languageCode == "ar") "en" else "ar"
                    coroutineScope.launch {
                        prefs.setLanguage(next)
                    }
                },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            val uid = user.uid
            key(uid) {
                val vm: OeBoxViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            OeBoxViewModel(
                                repository = OeBoxRepository(db),
                                preferences = TvPreferencesStore(app),
                                appContext = app,
                                currentUserId = uid,
                                userDisplayName = user.displayName ?: "OEBox TV User",
                                userEmail = user.email ?: ""
                            )
                        }
                    }
                )
                OeBoxAdaptiveShell(
                    viewModel = vm,
                    userEmail = user.email ?: "",
                    onSignOut = {
                        val cm = CredentialManager.create(context)
                        signOutUser(cm, coroutineScope)
                    }
                )
            }
        }
    }
}

@Composable
private fun OeBoxAdaptiveShell(
    viewModel: OeBoxViewModel,
    userEmail: String,
    onSignOut: () -> Unit
) {
    val isTv = LocalIsTvMode.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val strings = remember(settings.languageCode) { tvStringsFor(settings.languageCode) }
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var currentDest by remember { mutableStateOf(TvDestination.HOME) }
    var activeVideo by remember { mutableStateOf<CloudItem?>(null) }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3500L)
            viewModel.clearBanner()
        }
    }

    if (currentDest != TvDestination.HOME && activeVideo == null) {
        BackHandler { currentDest = TvDestination.HOME }
    }

    if (activeVideo != null) {
        val videoItem = activeVideo!!
        Media3VideoPlayerScreen(
            item = videoItem,
            playableUri = viewModel.resolvePlayableUri(videoItem),
            initialSpeed = settings.defaultPlaybackSpeed,
            subtitleIso = settings.subtitleIso,
            strings = strings,
            onExit = { posMs ->
                viewModel.recordPlayback(videoItem.id, posMs)
                activeVideo = null
            }
        )
        return
    }

    if (isTv) {
        OeBoxTvMainShell(
            viewModel = viewModel,
            userEmail = userEmail,
            settings = settings,
            strings = strings,
            statusBanner = statusBanner,
            currentDest = currentDest,
            onNavigate = { currentDest = it },
            onPlayVideo = { activeVideo = it },
            onSignOut = onSignOut
        )
    } else {
        OeBoxPhoneMainShell(
            viewModel = viewModel,
            userEmail = userEmail,
            settings = settings,
            strings = strings,
            statusBanner = statusBanner,
            currentDest = currentDest,
            onNavigate = { currentDest = it },
            onPlayVideo = { activeVideo = it },
            onSignOut = onSignOut
        )
    }
}

@Composable
private fun OeBoxTvMainShell(
    viewModel: OeBoxViewModel,
    userEmail: String,
    settings: TvSettingsState,
    strings: TvStrings,
    statusBanner: String?,
    currentDest: TvDestination,
    onNavigate: (TvDestination) -> Unit,
    onPlayVideo: (CloudItem) -> Unit,
    onSignOut: () -> Unit
) {
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val navItems: List<Triple<TvDestination, String, ImageVector>> = remember(strings) {
        listOf(
            Triple(TvDestination.HOME, strings.navHome, Icons.Default.Folder),
            Triple(TvDestination.RECENT, strings.navRecent, Icons.Default.History),
            Triple(TvDestination.SHARED, strings.navShared, Icons.Default.Link),
            Triple(TvDestination.TRANSFERS, strings.navTransfers, Icons.Default.Download),
            Triple(TvDestination.MUSIC, strings.navMusic, Icons.Default.MusicNote),
            Triple(TvDestination.VAULT, strings.navVault, Icons.Default.Lock),
            Triple(TvDestination.SETTINGS, strings.navSettings, Icons.Default.Settings)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OeBoxPalette.ObsidianBg)
    ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(OeBoxPalette.SurfaceDark)
                        .padding(horizontal = 12.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_art),
                            contentDescription = strings.appTitle,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        if (drawerState.currentValue == DrawerValue.Open) {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = OeBoxPalette.CyanPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    navItems.forEach { (dest, label, icon) ->
                        NavigationDrawerItem(
                            selected = currentDest == dest,
                            onClick = {
                                onNavigate(dest)
                                drawerState.setValue(DrawerValue.Closed)
                            },
                            modifier = Modifier.testTag("nav_item_${dest.name.lowercase()}"),
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = OeBoxPalette.CyanContainer,
                                selectedContentColor = OeBoxPalette.CyanPrimary,
                                focusedContainerColor = OeBoxPalette.SurfaceElevated,
                                focusedContentColor = OeBoxPalette.TextPrimary,
                                contentColor = OeBoxPalette.TextSecondary
                            ),
                            leadingContent = {
                                Icon(imageVector = icon, contentDescription = label)
                            }
                        ) {
                            Text(text = label, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    DestinationContent(
                        currentDest = currentDest,
                        viewModel = viewModel,
                        userEmail = userEmail,
                        settings = settings,
                        strings = strings,
                        onNavigate = onNavigate,
                        onPlayVideo = onPlayVideo,
                        onSignOut = onSignOut
                    )
                }

                // Persistent TV Mini-Music Player Bar when playing audio outside Music Lounge
                val activeAudio = musicState.currentTrack
                if (activeAudio != null && currentDest != TvDestination.MUSIC) {
                    MiniMusicPlayerBar(
                        trackName = activeAudio.name,
                        isPlaying = musicState.isPlaying,
                        openLabel = strings.navMusic,
                        onTogglePlayPause = { viewModel.musicController.togglePlayPause() },
                        onOpenMusic = { onNavigate(TvDestination.MUSIC) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 10.dp)
                    )
                }
            }
        }

        StatusBannerToast(
            statusBanner = statusBanner,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OeBoxPhoneMainShell(
    viewModel: OeBoxViewModel,
    userEmail: String,
    settings: TvSettingsState,
    strings: TvStrings,
    statusBanner: String?,
    currentDest: TvDestination,
    onNavigate: (TvDestination) -> Unit,
    onPlayVideo: (CloudItem) -> Unit,
    onSignOut: () -> Unit
) {
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()

    val bottomItems: List<Triple<TvDestination, String, ImageVector>> = remember(strings) {
        listOf(
            Triple(TvDestination.HOME, strings.navHome, Icons.Default.Folder),
            Triple(TvDestination.RECENT, strings.navRecent, Icons.Default.History),
            Triple(TvDestination.SHARED, strings.navShared, Icons.Default.Link),
            Triple(TvDestination.TRANSFERS, strings.navTransfers, Icons.Default.Download),
            Triple(TvDestination.MUSIC, strings.navMusic, Icons.Default.MusicNote)
        )
    }

    val topTitle = when (currentDest) {
        TvDestination.HOME -> strings.appTitle
        TvDestination.RECENT -> strings.navRecent
        TvDestination.SHARED -> strings.navShared
        TvDestination.TRANSFERS -> strings.navTransfers
        TvDestination.MUSIC -> strings.navMusic
        TvDestination.VAULT -> strings.navVault
        TvDestination.SETTINGS -> strings.navSettings
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OeBoxPalette.ObsidianBg)
    ) {
        Scaffold(
            containerColor = OeBoxPalette.ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = OeBoxPalette.SurfaceDark,
                        titleContentColor = OeBoxPalette.TextPrimary
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_art),
                                contentDescription = strings.appTitle,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = topTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = OeBoxPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { onNavigate(TvDestination.VAULT) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("phone_nav_vault"),
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = if (currentDest == TvDestination.VAULT) OeBoxPalette.CyanContainer else Color.Transparent,
                                contentColor = if (currentDest == TvDestination.VAULT) OeBoxPalette.CyanPrimary else OeBoxPalette.EmeraldTertiary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = strings.navVault
                            )
                        }
                        IconButton(
                            onClick = { onNavigate(TvDestination.SETTINGS) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("phone_nav_settings"),
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = if (currentDest == TvDestination.SETTINGS) OeBoxPalette.CyanContainer else Color.Transparent,
                                contentColor = if (currentDest == TvDestination.SETTINGS) OeBoxPalette.CyanPrimary else OeBoxPalette.TextSecondary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = strings.navSettings
                            )
                        }
                    }
                )
            },
            bottomBar = {
                Column(modifier = Modifier.background(OeBoxPalette.SurfaceDark)) {
                    val activeAudio = musicState.currentTrack
                    if (activeAudio != null && currentDest != TvDestination.MUSIC) {
                        MiniMusicPlayerBar(
                            trackName = activeAudio.name,
                            isPlaying = musicState.isPlaying,
                            openLabel = strings.navMusic,
                            onTogglePlayPause = { viewModel.musicController.togglePlayPause() },
                            onOpenMusic = { onNavigate(TvDestination.MUSIC) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    NavigationBar(
                        containerColor = OeBoxPalette.SurfaceDark,
                        contentColor = OeBoxPalette.TextPrimary
                    ) {
                        bottomItems.forEach { (dest, label, icon) ->
                            val selected = currentDest == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onNavigate(dest) },
                                modifier = Modifier.testTag("phone_nav_item_${dest.name.lowercase()}"),
                                icon = {
                                    androidx.compose.material3.Icon(
                                        imageVector = icon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    androidx.compose.material3.Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = OeBoxPalette.CyanPrimary,
                                    selectedTextColor = OeBoxPalette.CyanPrimary,
                                    indicatorColor = OeBoxPalette.CyanContainer,
                                    unselectedIconColor = OeBoxPalette.TextSecondary,
                                    unselectedTextColor = OeBoxPalette.TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                DestinationContent(
                    currentDest = currentDest,
                    viewModel = viewModel,
                    userEmail = userEmail,
                    settings = settings,
                    strings = strings,
                    onNavigate = onNavigate,
                    onPlayVideo = onPlayVideo,
                    onSignOut = onSignOut
                )
            }
        }

        StatusBannerToast(
            statusBanner = statusBanner,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 96.dp)
        )
    }
}

@Composable
private fun DestinationContent(
    currentDest: TvDestination,
    viewModel: OeBoxViewModel,
    userEmail: String,
    settings: TvSettingsState,
    strings: TvStrings,
    onNavigate: (TvDestination) -> Unit,
    onPlayVideo: (CloudItem) -> Unit,
    onSignOut: () -> Unit
) {
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val itemsState by viewModel.itemsState.collectAsStateWithLifecycle()
    val myBoxesState by viewModel.mySharedBoxes.collectAsStateWithLifecycle()
    val publicBoxesState by viewModel.publicSharedBoxes.collectAsStateWithLifecycle()
    val selectedBox by viewModel.selectedBox.collectAsStateWithLifecycle()
    val boxItems by viewModel.selectedBoxItems.collectAsStateWithLifecycle()
    val boxComments by viewModel.selectedBoxComments.collectAsStateWithLifecycle()
    val transferTasks by viewModel.transferTasks.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()

    when (currentDest) {
        TvDestination.HOME -> HomeFilesScreen(
            itemsState = itemsState,
            settings = settings,
            strings = strings,
            onPlayVideo = onPlayVideo,
            onPlayAudio = { track, queue ->
                viewModel.playAudioTrack(track, queue)
                onNavigate(TvDestination.MUSIC)
            },
            onOpenVaultTab = { onNavigate(TvDestination.VAULT) },
            onCreateFolder = { parentId, name -> viewModel.createFolder(parentId, name) },
            onAddMediaLink = { parentId, name, url -> viewModel.addMediaLink(parentId, name, url) },
            onRename = { id, newName -> viewModel.renameItem(id, newName) },
            onMoveRoot = { id -> viewModel.moveToRoot(id) },
            onCopy = { item -> viewModel.copyItem(item) },
            onToggleFavorite = { item -> viewModel.toggleFavorite(item) },
            onToggleVault = { item -> viewModel.toggleVaulted(item) },
            onDownload = { item ->
                viewModel.startOfflineDownload(item)
                onNavigate(TvDestination.TRANSFERS)
            },
            onDelete = { id -> viewModel.deleteItem(id) },
            onSetViewMode = { viewModel.setViewMode(it) },
            onSetSort = { f, d -> viewModel.setSort(f, d) }
        )

        TvDestination.RECENT -> RecentOfflineScreen(
            itemsState = itemsState,
            settings = settings,
            strings = strings,
            onPlayVideo = onPlayVideo,
            onPlayAudio = { track, queue ->
                viewModel.playAudioTrack(track, queue)
                onNavigate(TvDestination.MUSIC)
            },
            onToggleHideRecent = { viewModel.setRecentHidden(it) },
            onClearRecent = { viewModel.clearRecent(it) }
        )

        TvDestination.SHARED -> SharedLinksScreen(
            myBoxesState = myBoxesState,
            publicBoxesState = publicBoxesState,
            selectedBox = selectedBox,
            boxItems = boxItems,
            comments = boxComments,
            currentUserId = viewModel.currentUserId,
            strings = strings,
            onSelectBox = { viewModel.selectSharedBox(it) },
            onJoinByCode = { viewModel.joinSharedBox(it) },
            onCreateBox = { title, desc -> viewModel.createSharedBox(title, desc) },
            onPlaySharedItem = onPlayVideo,
            onSaveSharedItem = { viewModel.saveSharedItemToMyFiles(it, strings.savedToast) },
            onPostComment = { box, text, replyId -> viewModel.postComment(box, text, replyId) },
            onLikeComment = { bId, cId -> viewModel.likeComment(bId, cId) },
            onPinComment = { bId, comment -> viewModel.togglePinComment(bId, comment) }
        )

        TvDestination.TRANSFERS -> TransfersScreen(
            tasks = transferTasks,
            strings = strings,
            onPause = { viewModel.transferManager.pauseDownload(it) },
            onResumeOrRetry = { viewModel.transferManager.resumeOrRetry(it) },
            onRemove = { viewModel.transferManager.removeTask(it) }
        )

        TvDestination.MUSIC -> MusicLoungeScreen(
            itemsState = itemsState,
            musicState = musicState,
            strings = strings,
            onPlayTrack = { track, queue -> viewModel.playAudioTrack(track, queue) },
            onTogglePlayPause = { viewModel.musicController.togglePlayPause() },
            onNext = { viewModel.musicController.playNext() },
            onPrevious = { viewModel.musicController.playPrevious() },
            onSeekBy = { viewModel.musicController.seekBy(it) },
            onCycleLoopMode = { viewModel.musicController.cycleLoopMode() }
        )

        TvDestination.VAULT -> PrivacyVaultScreen(
            itemsState = itemsState,
            settings = settings,
            isUnlocked = vaultUnlocked,
            strings = strings,
            onCreatePin = { viewModel.createVaultPin(it) },
            onVerifyPin = { pin, cb -> viewModel.verifyVaultPin(pin, cb) },
            onLockVault = { viewModel.lockVault() },
            onResetPin = { viewModel.resetVaultPin() },
            onPlayVideo = onPlayVideo,
            onPlayAudio = { track, queue ->
                viewModel.playAudioTrack(track, queue)
                onNavigate(TvDestination.MUSIC)
            },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onRemoveFromVault = { viewModel.toggleVaulted(it) },
            onDelete = { viewModel.deleteItem(it) }
        )

        TvDestination.SETTINGS -> SettingsScreen(
            profile = profile,
            userEmail = userEmail,
            settings = settings,
            subtitleLanguages = viewModel.subtitleLanguages,
            strings = strings,
            onSetLanguage = { viewModel.setLanguage(it) },
            onSetInterfaceMode = { viewModel.setInterfaceMode(it) },
            onSetSubtitleIso = { viewModel.setSubtitleIso(it) },
            onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
            onSignOut = onSignOut
        )
    }
}

@Composable
private fun MiniMusicPlayerBar(
    trackName: String,
    isPlaying: Boolean,
    openLabel: String,
    onTogglePlayPause: () -> Unit,
    onOpenMusic: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.VioletContainer),
        modifier = modifier,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = OeBoxPalette.CyanPrimary)
                Text(
                    text = trackName,
                    style = MaterialTheme.typography.titleMedium,
                    color = OeBoxPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_toggle")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause"
                    )
                }
                Button(
                    onClick = onOpenMusic,
                    modifier = Modifier.testTag("mini_player_open"),
                    colors = ButtonDefaults.colors(
                        containerColor = OeBoxPalette.CyanPrimary,
                        contentColor = Color(0xFF041B29)
                    )
                ) {
                    Text(openLabel, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun StatusBannerToast(
    statusBanner: String?,
    modifier: Modifier = Modifier
) {
    if (statusBanner != null) {
        Surface(
            colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.CyanContainer),
            shape = RoundedCornerShape(14.dp),
            modifier = modifier
        ) {
            Text(
                text = statusBanner,
                style = MaterialTheme.typography.titleMedium,
                color = OeBoxPalette.TextPrimary,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            )
        }
    }
}
