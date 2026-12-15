package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BoxComment
import com.example.data.model.CloudItem
import com.example.data.model.MediaType
import com.example.data.model.SharedBoxItem
import com.example.data.model.SharedLinkBox
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class OeBoxRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamFailure(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeUserItems(userId: String): Flow<List<CloudItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch." }
        val path = "users/$userId/items"
        emitAll(
            db.collection("users").document(userId).collection("items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamFailure(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMySharedBoxes(userId: String): Flow<List<SharedLinkBox>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch." }
        val path = "sharedBoxes"
        emitAll(
            db.collection("sharedBoxes")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SharedLinkBox::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamFailure(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePublicSharedBoxes(): Flow<List<SharedLinkBox>> = flow {
        val uid = requireUserId()
        val path = "sharedBoxes"
        emitAll(
            db.collection("sharedBoxes")
                .whereEqualTo("publicBox", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SharedLinkBox::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamFailure(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeBoxItems(boxId: String, publicBox: Boolean, userId: String): Flow<List<SharedBoxItem>> = flow {
        val uid = requireUserId()
        val path = "sharedBoxes/$boxId/boxItems"
        val query = if (publicBox) {
            db.collection("sharedBoxes").document(boxId).collection("boxItems")
                .whereEqualTo("publicBox", true)
        } else {
            db.collection("sharedBoxes").document(boxId).collection("boxItems")
                .whereArrayContains("memberUids", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SharedBoxItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamFailure(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeBoxComments(boxId: String, publicBox: Boolean, userId: String): Flow<List<BoxComment>> = flow {
        val uid = requireUserId()
        val path = "sharedBoxes/$boxId/comments"
        val query = if (publicBox) {
            db.collection("sharedBoxes").document(boxId).collection("comments")
                .whereEqualTo("publicBox", true)
        } else {
            db.collection("sharedBoxes").document(boxId).collection("comments")
                .whereArrayContains("memberUids", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BoxComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamFailure(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserSeeded(displayName: String, email: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val userDocRef = db.collection("users").document(uid)
            val snap = userDocRef.get().await()
            val safeName = displayName.trim().ifBlank { "OEBox TV User" }.take(80)
            val safeEmail = email.trim().take(120)

            if (!snap.exists()) {
                val items = starterCloudItems(uid)
                val usedBytes = items.sumOf { (_, payload) -> (payload["sizeBytes"] as? Long) ?: 0L }
                userDocRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "storageUsedBytes" to usedBytes,
                        "storageQuotaBytes" to (20L * 1024L * 1024L * 1024L * 1024L),
                        "seeded" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                items.forEach { (itemId, payload) ->
                    userDocRef.collection("items").document(itemId).set(payload).await()
                }
                seedStarterPublicBox(uid, safeName)
            } else {
                val seeded = snap.getBoolean("seeded") ?: false
                if (!seeded) {
                    val items = starterCloudItems(uid)
                    items.forEach { (itemId, payload) ->
                        userDocRef.collection("items").document(itemId).set(payload).await()
                    }
                    userDocRef.update(
                        mapOf(
                            "seeded" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedStarterPublicBox(uid: String, ownerName: String) {
        val boxId = "oebox_cinema_4k"
        val boxRef = db.collection("sharedBoxes").document(boxId)
        val existingBox = try {
            boxRef.get().await()
        } catch (_: Exception) {
            null
        }
        if (existingBox == null || !existingBox.exists()) {
            boxRef.set(
                mapOf(
                    "shareCode" to "OEBOX4K",
                    "title" to "سينما OEBox 4K المفتوحة",
                    "description" to "مجموعة أفلام قصيرة ومقاطع تجريبية عالية الدقة بدون إعلانات.",
                    "ownerId" to uid,
                    "ownerName" to ownerName,
                    "publicBox" to true,
                    "memberUids" to listOf(uid),
                    "itemCount" to 3L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val starterBoxItems = listOf(
                "box_sintel" to mapOf(
                    "boxId" to boxId,
                    "ownerId" to uid,
                    "publicBox" to true,
                    "memberUids" to listOf(uid),
                    "name" to "Sintel - Blender Open Movie.mp4",
                    "mediaType" to MediaType.VIDEO.name,
                    "mimeType" to "video/mp4",
                    "sizeBytes" to 124_000_000L,
                    "streamUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                    "thumbnailUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
                    "durationMs" to 888_000L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "box_tears" to mapOf(
                    "boxId" to boxId,
                    "ownerId" to uid,
                    "publicBox" to true,
                    "memberUids" to listOf(uid),
                    "name" to "Tears of Steel 4K.mp4",
                    "mediaType" to MediaType.VIDEO.name,
                    "mimeType" to "video/mp4",
                    "sizeBytes" to 185_000_000L,
                    "streamUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                    "thumbnailUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
                    "durationMs" to 734_000L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "box_sound" to mapOf(
                    "boxId" to boxId,
                    "ownerId" to uid,
                    "publicBox" to true,
                    "memberUids" to listOf(uid),
                    "name" to "Ambient Cinema Score.mp3",
                    "mediaType" to MediaType.AUDIO.name,
                    "mimeType" to "audio/mpeg",
                    "sizeBytes" to 9_200_000L,
                    "streamUrl" to "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                    "thumbnailUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerFun.jpg",
                    "durationMs" to 372_000L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            starterBoxItems.forEach { (itemId, payload) ->
                boxRef.collection("boxItems").document(itemId).set(payload).await()
            }
            boxRef.collection("comments").document("welcome_comment").set(
                mapOf(
                    "boxId" to boxId,
                    "authorId" to uid,
                    "authorName" to ownerName,
                    "text" to "مرحباً بكم في صندوق الروابط السحابية المشترك بدون إعلانات!",
                    "replyToId" to "",
                    "publicBox" to true,
                    "memberUids" to listOf(uid),
                    "likesCount" to 1L,
                    "pinned" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun createFolder(parentId: String, name: String): Result<Unit> {
        val cleanName = name.trim().take(140)
        require(cleanName.isNotBlank()) { "Folder name required" }
        return createCloudItem(
            parentId = parentId.ifBlank { "root" },
            name = cleanName,
            mediaType = MediaType.FOLDER,
            mimeType = "inode/directory",
            sizeBytes = 0L,
            streamUrl = "",
            thumbnailUrl = "",
            durationMs = 0L
        )
    }

    suspend fun createCloudItem(
        parentId: String,
        name: String,
        mediaType: MediaType,
        mimeType: String,
        sizeBytes: Long,
        streamUrl: String,
        thumbnailUrl: String,
        durationMs: Long,
        vaulted: Boolean = false
    ): Result<Unit> {
        var path = "users/items"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(140)
            require(cleanName.isNotBlank()) { "Item name must not be blank" }
            val docId = "item_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            path = "users/$uid/items/$docId"
            val payload = mapOf(
                "userId" to uid,
                "parentId" to parentId.ifBlank { "root" }.take(128),
                "name" to cleanName,
                "mediaType" to mediaType.name,
                "mimeType" to mimeType.take(80),
                "sizeBytes" to sizeBytes.coerceAtLeast(0L),
                "streamUrl" to streamUrl.take(1000),
                "thumbnailUrl" to thumbnailUrl.take(1000),
                "durationMs" to durationMs.coerceAtLeast(0L),
                "lastPositionMs" to 0L,
                "favorite" to false,
                "vaulted" to vaulted,
                "offlineCached" to false,
                "lastOpenedAtMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("items").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameItem(itemId: String, newName: String): Result<Unit> =
        updateItemFields(itemId, mapOf("name" to newName.trim().take(140)))

    suspend fun moveItem(itemId: String, targetParentId: String): Result<Unit> =
        updateItemFields(itemId, mapOf("parentId" to targetParentId.ifBlank { "root" }.take(128)))

    suspend fun copyItem(item: CloudItem, targetParentId: String): Result<Unit> =
        createCloudItem(
            parentId = targetParentId,
            name = "${item.name} (Copy)".take(140),
            mediaType = item.resolvedType,
            mimeType = item.mimeType,
            sizeBytes = item.sizeBytes,
            streamUrl = item.streamUrl,
            thumbnailUrl = item.thumbnailUrl,
            durationMs = item.durationMs,
            vaulted = item.vaulted
        )

    suspend fun toggleFavorite(item: CloudItem): Result<Unit> =
        updateItemFields(item.id, mapOf("favorite" to !item.favorite))

    suspend fun toggleVaulted(item: CloudItem): Result<Unit> =
        updateItemFields(item.id, mapOf("vaulted" to !item.vaulted))

    suspend fun markOfflineCached(itemId: String, cached: Boolean): Result<Unit> =
        updateItemFields(itemId, mapOf("offlineCached" to cached))

    suspend fun recordPlayback(itemId: String, positionMs: Long): Result<Unit> =
        updateItemFields(
            itemId,
            mapOf(
                "lastPositionMs" to positionMs.coerceAtLeast(0L),
                "lastOpenedAtMs" to System.currentTimeMillis()
            )
        )

    suspend fun clearRecentHistory(items: List<CloudItem>): Result<Unit> {
        var path = "users/items"
        return try {
            val uid = requireUserId()
            items.filter { it.lastOpenedAtMs > 0L }.forEach { item ->
                path = "users/$uid/items/${item.id}"
                db.collection("users").document(uid).collection("items").document(item.id)
                    .update(
                        mapOf(
                            "lastOpenedAtMs" to 0L,
                            "lastPositionMs" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteItem(itemId: String): Result<Unit> {
        var path = "users/items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            path = "users/$uid/items/$itemId"
            db.collection("users").document(uid).collection("items").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun updateItemFields(itemId: String, fields: Map<String, Any>): Result<Unit> {
        var path = "users/items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "Item ID required" }
            path = "users/$uid/items/$itemId"
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).collection("items").document(itemId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createSharedBox(title: String, description: String, ownerName: String, publicBox: Boolean): Result<String> {
        var path = "sharedBoxes"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotBlank()) { "Box title required" }
            val boxId = "box_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val shareCode = "TV${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"
            path = "sharedBoxes/$boxId"
            db.collection("sharedBoxes").document(boxId).set(
                mapOf(
                    "shareCode" to shareCode,
                    "title" to cleanTitle,
                    "description" to description.trim().take(400),
                    "ownerId" to uid,
                    "ownerName" to ownerName.trim().ifBlank { "OEBox User" }.take(80),
                    "publicBox" to publicBox,
                    "memberUids" to listOf(uid),
                    "itemCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(shareCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinBoxByCode(code: String): Result<SharedLinkBox> {
        val cleanCode = code.trim().uppercase()
        var path = "sharedBoxes"
        return try {
            val uid = requireUserId()
            require(cleanCode.length >= 4) { "Invalid share code" }
            val snap = db.collection("sharedBoxes")
                .whereEqualTo("publicBox", true)
                .whereEqualTo("shareCode", cleanCode)
                .get()
                .await()
            val doc = snap.documents.firstOrNull()
                ?: return Result.failure(IllegalArgumentException("No public shared box found for code $cleanCode"))
            val box = doc.toObject(SharedLinkBox::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Malformed box"))
            path = doc.reference.path
            if (uid !in box.memberUids && box.memberUids.size < 50) {
                val updatedMembers = (box.memberUids + uid).distinct()
                doc.reference.update(
                    mapOf(
                        "memberUids" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(box)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSharedItemToMyFiles(sharedItem: SharedBoxItem): Result<Unit> {
        return createCloudItem(
            parentId = "root",
            name = sharedItem.name,
            mediaType = sharedItem.resolvedType,
            mimeType = sharedItem.mimeType,
            sizeBytes = sharedItem.sizeBytes,
            streamUrl = sharedItem.streamUrl,
            thumbnailUrl = sharedItem.thumbnailUrl,
            durationMs = sharedItem.durationMs
        )
    }

    suspend fun postComment(
        box: SharedLinkBox,
        authorName: String,
        text: String,
        replyToId: String = ""
    ): Result<Unit> {
        var path = "sharedBoxes/${box.id}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotBlank()) { "Comment cannot be empty" }
            val commentId = "c_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            path = "sharedBoxes/${box.id}/comments/$commentId"
            val members = if (box.memberUids.isEmpty()) listOf(uid) else box.memberUids.take(50)
            db.collection("sharedBoxes").document(box.id).collection("comments").document(commentId).set(
                mapOf(
                    "boxId" to box.id,
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "TV Viewer" }.take(80),
                    "text" to cleanText,
                    "replyToId" to replyToId.take(128),
                    "publicBox" to box.publicBox,
                    "memberUids" to members,
                    "likesCount" to 0L,
                    "pinned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun likeComment(boxId: String, commentId: String): Result<Unit> {
        val path = "sharedBoxes/$boxId/comments/$commentId"
        return try {
            requireUserId()
            db.collection("sharedBoxes").document(boxId).collection("comments").document(commentId)
                .update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinComment(boxId: String, comment: BoxComment): Result<Unit> {
        val path = "sharedBoxes/$boxId/comments/${comment.id}"
        return try {
            val uid = requireUserId()
            check(comment.authorId == uid) { "Only comment author can pin/edit" }
            db.collection("sharedBoxes").document(boxId).collection("comments").document(comment.id)
                .update(
                    mapOf(
                        "pinned" to !comment.pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamFailure(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    private fun starterCloudItems(uid: String): List<Pair<String, Map<String, Any>>> {
        val nowMs = System.currentTimeMillis()
        return listOf(
            "folder_movies" to mapOf(
                "userId" to uid,
                "parentId" to "root",
                "name" to "أفلام 4K وعروض",
                "mediaType" to MediaType.FOLDER.name,
                "mimeType" to "inode/directory",
                "sizeBytes" to 0L,
                "streamUrl" to "",
                "thumbnailUrl" to "",
                "durationMs" to 0L,
                "lastPositionMs" to 0L,
                "favorite" to true,
                "vaulted" to false,
                "offlineCached" to false,
                "lastOpenedAtMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "folder_music" to mapOf(
                "userId" to uid,
                "parentId" to "root",
                "name" to "مكتبة الموسيقى",
                "mediaType" to MediaType.FOLDER.name,
                "mimeType" to "inode/directory",
                "sizeBytes" to 0L,
                "streamUrl" to "",
                "thumbnailUrl" to "",
                "durationMs" to 0L,
                "lastPositionMs" to 0L,
                "favorite" to false,
                "vaulted" to false,
                "offlineCached" to false,
                "lastOpenedAtMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "video_bbb" to mapOf(
                "userId" to uid,
                "parentId" to "root",
                "name" to "Big Buck Bunny (1080p).mp4",
                "mediaType" to MediaType.VIDEO.name,
                "mimeType" to "video/mp4",
                "sizeBytes" to 158_000_000L,
                "streamUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                "thumbnailUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
                "durationMs" to 596_000L,
                "lastPositionMs" to 45_000L,
                "favorite" to true,
                "vaulted" to false,
                "offlineCached" to false,
                "lastOpenedAtMs" to nowMs - 3_600_000L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "video_elephant" to mapOf(
                "userId" to uid,
                "parentId" to "folder_movies",
                "name" to "Elephants Dream HD.mp4",
                "mediaType" to MediaType.VIDEO.name,
                "mimeType" to "video/mp4",
                "sizeBytes" to 122_000_000L,
                "streamUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                "thumbnailUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ElephantsDream.jpg",
                "durationMs" to 653_000L,
                "lastPositionMs" to 0L,
                "favorite" to false,
                "vaulted" to false,
                "offlineCached" to false,
                "lastOpenedAtMs" to nowMs - 7_200_000L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "video_sintel" to mapOf(
                "userId" to uid,
                "parentId" to "folder_movies",
                "name" to "Sintel Cinema Edition.mp4",
                "mediaType" to MediaType.VIDEO.name,
                "mimeType" to "video/mp4",
                "sizeBytes" to 184_000_000L,
                "streamUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                "thumbnailUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
                "durationMs" to 888_000L,
                "lastPositionMs" to 0L,
                "favorite" to true,
                "vaulted" to false,
                "offlineCached" to false,
                "lastOpenedAtMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "audio_helix_1" to mapOf(
                "userId" to uid,
                "parentId" to "folder_music",
                "name" to "Ambient Horizon - Track 01.mp3",
                "mediaType" to MediaType.AUDIO.name,
                "mimeType" to "audio/mpeg",
                "sizeBytes" to 8_400_000L,
                "streamUrl" to "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                "thumbnailUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerBlazes.jpg",
                "durationMs" to 372_000L,
                "lastPositionMs" to 0L,
                "favorite" to true,
                "vaulted" to false,
                "offlineCached" to false,
                "lastOpenedAtMs" to nowMs - 1_800_000L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "audio_helix_2" to mapOf(
                "userId" to uid,
                "parentId" to "folder_music",
                "name" to "Midnight Synthwave - Track 02.mp3",
                "mediaType" to MediaType.AUDIO.name,
                "mimeType" to "audio/mpeg",
                "sizeBytes" to 7_900_000L,
                "streamUrl" to "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                "thumbnailUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerEscapes.jpg",
                "durationMs" to 425_000L,
                "lastPositionMs" to 0L,
                "favorite" to false,
                "vaulted" to false,
                "offlineCached" to false,
                "lastOpenedAtMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "image_gallery_1" to mapOf(
                "userId" to uid,
                "parentId" to "root",
                "name" to "Cinema Poster Art.jpg",
                "mediaType" to MediaType.IMAGE.name,
                "mimeType" to "image/jpeg",
                "sizeBytes" to 1_450_000L,
                "streamUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
                "thumbnailUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
                "durationMs" to 0L,
                "lastPositionMs" to 0L,
                "favorite" to false,
                "vaulted" to false,
                "offlineCached" to false,
                "lastOpenedAtMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "doc_guide" to mapOf(
                "userId" to uid,
                "parentId" to "root",
                "name" to "دليل استخدام OEBox TV.txt",
                "mediaType" to MediaType.DOCUMENT.name,
                "mimeType" to "text/plain",
                "sizeBytes" to 4_096L,
                "streamUrl" to "oebox://guide",
                "thumbnailUrl" to "",
                "durationMs" to 0L,
                "lastPositionMs" to 0L,
                "favorite" to false,
                "vaulted" to false,
                "offlineCached" to true,
                "lastOpenedAtMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }
}
