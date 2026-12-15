package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.model.BoxComment
import com.example.data.model.CloudItem
import com.example.data.model.MediaType
import com.example.data.model.SharedBoxItem
import com.example.data.model.SharedLinkBox
import com.example.data.model.SubtitleLanguage
import com.example.data.model.TransferTask
import com.example.data.model.UserProfile
import com.example.data.preferences.TvPreferencesStore
import com.example.data.preferences.TvSettingsState
import com.example.data.repository.OeBoxRepository
import com.example.data.transfer.TransferDownloadManager
import com.example.media.MusicPlayerController
import com.example.media.MusicPlayerState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class OeBoxViewModel(
    private val repository: OeBoxRepository,
    private val preferences: TvPreferencesStore,
    appContext: Context,
    val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true }

    val settings: StateFlow<TvSettingsState> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), TvSettingsState())

    val transferManager = TransferDownloadManager(
        context = appContext,
        scope = viewModelScope,
        onDownloadCompleted = { itemId ->
            repository.markOfflineCached(itemId, true)
        }
    )

    val transferTasks: StateFlow<List<TransferTask>> = transferManager.tasks

    val musicController = MusicPlayerController(appContext, viewModelScope)
    val musicState: StateFlow<MusicPlayerState> = musicController.state

    val subtitleLanguages: List<SubtitleLanguage> = runCatching {
        val raw = appContext.resources.openRawResource(R.raw.subtitle_languages)
            .bufferedReader().use { it.readText() }
        json.decodeFromString<List<SubtitleLanguage>>(raw)
            .filter { it.iso639.isNotBlank() }
            .distinctBy { it.iso639 }
            .take(30)
    }.getOrDefault(
        listOf(
            SubtitleLanguage("ara", "ar", "Arabic"),
            SubtitleLanguage("eng", "en", "English"),
            SubtitleLanguage("fre", "fr", "French"),
            SubtitleLanguage("spa", "es", "Spanish")
        )
    )

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            if (unwrapFirestoreError(error) == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val itemsState: StateFlow<UiState<List<CloudItem>>> = repository.observeUserItems(currentUserId)
        .map<List<CloudItem>, UiState<List<CloudItem>>> { UiState.Success(it) }
        .catch { error ->
            val fs = unwrapFirestoreError(error)
            if (fs == null && error is CancellationException) throw error
            val root = fs ?: error
            Log.w(TAG, "Error observing user items", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load cloud files"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val mySharedBoxes: StateFlow<UiState<List<SharedLinkBox>>> = repository.observeMySharedBoxes(currentUserId)
        .map<List<SharedLinkBox>, UiState<List<SharedLinkBox>>> { UiState.Success(it) }
        .catch { error ->
            val fs = unwrapFirestoreError(error)
            if (fs == null && error is CancellationException) throw error
            emit(UiState.Error((fs ?: error).localizedMessage ?: "Failed to load joined boxes"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicSharedBoxes: StateFlow<UiState<List<SharedLinkBox>>> = repository.observePublicSharedBoxes()
        .map<List<SharedLinkBox>, UiState<List<SharedLinkBox>>> { UiState.Success(it) }
        .catch { error ->
            val fs = unwrapFirestoreError(error)
            if (fs == null && error is CancellationException) throw error
            emit(UiState.Error((fs ?: error).localizedMessage ?: "Failed to load public boxes"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _selectedBox = MutableStateFlow<SharedLinkBox?>(null)
    val selectedBox: StateFlow<SharedLinkBox?> = _selectedBox.asStateFlow()

    val selectedBoxItems: StateFlow<List<SharedBoxItem>> = _selectedBox
        .flatMapLatest { box ->
            if (box == null) flowOf(emptyList())
            else repository.observeBoxItems(box.id, box.publicBox, currentUserId)
                .catch { error ->
                    if (unwrapFirestoreError(error) == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedBoxComments: StateFlow<List<BoxComment>> = _selectedBox
        .flatMapLatest { box ->
            if (box == null) flowOf(emptyList())
            else repository.observeBoxComments(box.id, box.publicBox, currentUserId)
                .catch { error ->
                    if (unwrapFirestoreError(error) == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserSeeded(userDisplayName, userEmail)
        }
    }

    fun selectSharedBox(box: SharedLinkBox?) {
        _selectedBox.value = box
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showMessage(msg: String) {
        _statusBanner.value = msg
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { preferences.setLanguage(code) }
    }

    fun setViewMode(mode: com.example.data.model.ViewMode) {
        viewModelScope.launch { preferences.setViewMode(mode) }
    }

    fun setSort(field: com.example.data.model.SortField, dir: com.example.data.model.SortDirection) {
        viewModelScope.launch { preferences.setSort(field, dir) }
    }

    fun setSubtitleIso(iso: String) {
        viewModelScope.launch { preferences.setSubtitleIso(iso) }
    }

    fun setRecentHidden(hidden: Boolean) {
        viewModelScope.launch { preferences.setRecentHidden(hidden) }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch { preferences.setPlaybackSpeed(speed) }
    }

    fun setInterfaceMode(mode: com.example.data.model.InterfaceMode) {
        viewModelScope.launch { preferences.setInterfaceMode(mode) }
    }

    fun createVaultPin(pin: String) {
        viewModelScope.launch {
            preferences.setVaultPin(pin)
            _vaultUnlocked.value = true
        }
    }

    fun verifyVaultPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = preferences.verifyVaultPin(pin)
            if (ok) _vaultUnlocked.value = true
            onResult(ok)
        }
    }

    fun lockVault() {
        _vaultUnlocked.value = false
    }

    fun resetVaultPin() {
        viewModelScope.launch {
            preferences.clearVaultPin()
            _vaultUnlocked.value = false
        }
    }

    fun createFolder(parentId: String, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createFolder(parentId, name).onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun addMediaLink(parentId: String, name: String, url: String) {
        if (name.isBlank() || url.isBlank()) return
        val lower = url.lowercase()
        val mediaType = when {
            lower.endsWith(".mp3") || lower.endsWith(".aac") || lower.endsWith(".flac") || lower.endsWith(".wav") -> MediaType.AUDIO
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp") -> MediaType.IMAGE
            lower.endsWith(".pdf") || lower.endsWith(".txt") -> MediaType.DOCUMENT
            else -> MediaType.VIDEO
        }
        val mime = when (mediaType) {
            MediaType.AUDIO -> "audio/mpeg"
            MediaType.IMAGE -> "image/jpeg"
            MediaType.DOCUMENT -> "application/pdf"
            else -> if (lower.contains(".m3u8")) "application/x-mpegURL" else "video/mp4"
        }
        viewModelScope.launch {
            repository.createCloudItem(
                parentId = parentId,
                name = name,
                mediaType = mediaType,
                mimeType = mime,
                sizeBytes = 42_000_000L,
                streamUrl = url.trim(),
                thumbnailUrl = if (mediaType == MediaType.IMAGE) url.trim() else "",
                durationMs = 0L
            ).onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun renameItem(itemId: String, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renameItem(itemId, newName).onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun moveToRoot(itemId: String) {
        viewModelScope.launch {
            repository.moveItem(itemId, "root").onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun copyItem(item: CloudItem) {
        viewModelScope.launch {
            repository.copyItem(item, item.parentId).onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun toggleFavorite(item: CloudItem) {
        viewModelScope.launch {
            repository.toggleFavorite(item).onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun toggleVaulted(item: CloudItem) {
        viewModelScope.launch {
            repository.toggleVaulted(item).onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteItem(itemId).onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun startOfflineDownload(item: CloudItem) {
        transferManager.startDownload(item)
    }

    fun resolvePlayableUri(item: CloudItem): String {
        val local: File? = transferManager.localFileFor(item.id)
        return if (local != null && local.exists() && local.length() > 0L) {
            local.toURI().toString()
        } else {
            item.streamUrl
        }
    }

    fun recordPlayback(itemId: String, positionMs: Long) {
        viewModelScope.launch {
            repository.recordPlayback(itemId, positionMs)
        }
    }

    fun clearRecent(items: List<CloudItem>) {
        viewModelScope.launch {
            repository.clearRecentHistory(items).onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun createSharedBox(title: String, desc: String, publicBox: Boolean = true) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.createSharedBox(title, desc, userDisplayName, publicBox)
                .onSuccess { code -> _statusBanner.value = "Share Code: $code" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun joinSharedBox(code: String) {
        if (code.isBlank()) return
        viewModelScope.launch {
            repository.joinBoxByCode(code)
                .onSuccess { box -> _selectedBox.value = box }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun saveSharedItemToMyFiles(sharedItem: SharedBoxItem, savedLabel: String) {
        viewModelScope.launch {
            repository.saveSharedItemToMyFiles(sharedItem)
                .onSuccess { _statusBanner.value = savedLabel }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun postComment(box: SharedLinkBox, text: String, replyToId: String = "") {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.postComment(box, userDisplayName, text, replyToId)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun likeComment(boxId: String, commentId: String) {
        viewModelScope.launch {
            repository.likeComment(boxId, commentId)
        }
    }

    fun togglePinComment(boxId: String, comment: BoxComment) {
        viewModelScope.launch {
            repository.togglePinComment(boxId, comment)
        }
    }

    fun playAudioTrack(track: CloudItem, allAudio: List<CloudItem>) {
        val queue = if (allAudio.any { it.id == track.id }) allAudio else listOf(track)
        val idx = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        musicController.playQueue(queue, idx)
        recordPlayback(track.id, 0L)
    }

    override fun onCleared() {
        super.onCleared()
        musicController.release()
        transferManager.releaseAll()
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    private companion object {
        const val TAG = "OeBoxViewModel"
    }
}
