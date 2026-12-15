package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.serialization.Serializable

enum class MediaType {
    FOLDER, VIDEO, AUDIO, IMAGE, DOCUMENT;

    companion object {
        fun fromRaw(raw: String): MediaType =
            entries.firstOrNull { it.name == raw.uppercase() } ?: DOCUMENT
    }
}

enum class SortField { NAME, DATE, SIZE }
enum class SortDirection { ASC, DESC }
enum class ViewMode { GRID, LIST }
enum class LoopMode { REPEAT_ALL, REPEAT_ONE, SHUFFLE }
enum class TransferStatus { QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED }
enum class InterfaceMode { AUTO, TV, PHONE }

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val storageUsedBytes: Long = 0L,
    val storageQuotaBytes: Long = 20L * 1024L * 1024L * 1024L * 1024L, // 20 TB unlocked
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val parentId: String = "root",
    val name: String = "",
    val mediaType: String = MediaType.DOCUMENT.name,
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val streamUrl: String = "",
    val thumbnailUrl: String = "",
    val durationMs: Long = 0L,
    val lastPositionMs: Long = 0L,
    val favorite: Boolean = false,
    val vaulted: Boolean = false,
    val offlineCached: Boolean = false,
    val lastOpenedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedType: MediaType get() = MediaType.fromRaw(mediaType)
}

@Keep
@IgnoreExtraProperties
data class SharedLinkBox(
    @DocumentId val id: String = "",
    val shareCode: String = "",
    val title: String = "",
    val description: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val publicBox: Boolean = true,
    val memberUids: List<String> = emptyList(),
    val itemCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SharedBoxItem(
    @DocumentId val id: String = "",
    val boxId: String = "",
    val ownerId: String = "",
    val publicBox: Boolean = true,
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val mediaType: String = MediaType.VIDEO.name,
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val streamUrl: String = "",
    val thumbnailUrl: String = "",
    val durationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedType: MediaType get() = MediaType.fromRaw(mediaType)
}

@Keep
@IgnoreExtraProperties
data class BoxComment(
    @DocumentId val id: String = "",
    val boxId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val replyToId: String = "",
    val publicBox: Boolean = true,
    val memberUids: List<String> = emptyList(),
    val likesCount: Long = 0L,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class TransferTask(
    val id: String,
    val itemId: String,
    val title: String,
    val url: String,
    val mimeType: String,
    val status: TransferStatus,
    val progressPercent: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
    val localPath: String = "",
    val errorMessage: String? = null
)

@Serializable
data class SubtitleLanguage(
    val idSubLanguage: String = "all",
    val iso639: String = "",
    val languageName: String = "All"
)
