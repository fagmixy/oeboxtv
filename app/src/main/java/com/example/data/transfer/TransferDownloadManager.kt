package com.example.data.transfer

import android.content.Context
import com.example.data.model.CloudItem
import com.example.data.model.TransferStatus
import com.example.data.model.TransferTask
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class TransferDownloadManager(
    context: Context,
    private val scope: CoroutineScope,
    private val onDownloadCompleted: suspend (String) -> Unit
) {
    private val offlineDir = File(context.applicationContext.filesDir, "offline_media").apply {
        if (!exists()) mkdirs()
    }

    private val _tasks = MutableStateFlow<List<TransferTask>>(emptyList())
    val tasks: StateFlow<List<TransferTask>> = _tasks.asStateFlow()

    private val activeJobs = mutableMapOf<String, Job>()

    fun localFileFor(itemId: String): File? {
        return offlineDir.listFiles()?.firstOrNull { it.nameWithoutExtension == itemId }
    }

    fun startDownload(item: CloudItem) {
        if (item.streamUrl.isBlank() || item.streamUrl.startsWith("oebox://")) return
        val existing = _tasks.value.firstOrNull { it.itemId == item.id }
        if (existing != null && existing.status == TransferStatus.DOWNLOADING) return

        val taskId = existing?.id ?: "dl_${item.id}"
        val ext = item.name.substringAfterLast('.', "mp4").take(6).ifBlank { "bin" }
        val targetFile = File(offlineDir, "${item.id}.$ext")

        val initialTask = TransferTask(
            id = taskId,
            itemId = item.id,
            title = item.name,
            url = item.streamUrl,
            mimeType = item.mimeType,
            status = TransferStatus.QUEUED,
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = item.sizeBytes,
            speedBytesPerSec = 0L,
            localPath = targetFile.absolutePath
        )

        _tasks.update { list ->
            list.filterNot { it.id == taskId } + initialTask
        }

        launchDownloadJob(initialTask, targetFile)
    }

    fun pauseDownload(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        updateTask(taskId) { it.copy(status = TransferStatus.PAUSED, speedBytesPerSec = 0L) }
    }

    fun resumeOrRetry(taskId: String) {
        val task = _tasks.value.firstOrNull { it.id == taskId } ?: return
        val targetFile = File(task.localPath)
        launchDownloadJob(task.copy(status = TransferStatus.QUEUED, errorMessage = null), targetFile)
    }

    fun removeTask(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        val task = _tasks.value.firstOrNull { it.id == taskId }
        if (task != null && task.localPath.isNotBlank()) {
            File(task.localPath).delete()
        }
        _tasks.update { list -> list.filterNot { it.id == taskId } }
    }

    private fun launchDownloadJob(task: TransferTask, targetFile: File) {
        activeJobs.remove(task.id)?.cancel()
        val job = scope.launch(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                updateTask(task.id) { it.copy(status = TransferStatus.DOWNLOADING, errorMessage = null) }
                val url = URL(task.url)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    instanceFollowRedirects = true
                }
                connection.connect()
                val total = connection.contentLengthLong.takeIf { it > 0 } ?: task.totalBytes.coerceAtLeast(1L)
                val buffer = ByteArray(16 * 1024)
                var downloaded = 0L
                var windowStart = System.currentTimeMillis()
                var windowBytes = 0L

                connection.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        while (isActive) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            windowBytes += read

                            val now = System.currentTimeMillis()
                            val elapsed = now - windowStart
                            if (elapsed >= 350L || downloaded >= total) {
                                val speed = if (elapsed > 0L) (windowBytes * 1000L) / elapsed else 0L
                                val pct = ((downloaded * 100L) / total.coerceAtLeast(1L)).toInt().coerceIn(0, 100)
                                updateTask(task.id) {
                                    it.copy(
                                        downloadedBytes = downloaded,
                                        totalBytes = total,
                                        progressPercent = pct,
                                        speedBytesPerSec = speed
                                    )
                                }
                                windowStart = now
                                windowBytes = 0L
                            }
                        }
                    }
                }

                if (isActive) {
                    updateTask(task.id) {
                        it.copy(
                            status = TransferStatus.COMPLETED,
                            progressPercent = 100,
                            downloadedBytes = downloaded,
                            totalBytes = downloaded,
                            speedBytesPerSec = 0L
                        )
                    }
                    onDownloadCompleted(task.itemId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateTask(task.id) {
                    it.copy(
                        status = TransferStatus.FAILED,
                        speedBytesPerSec = 0L,
                        errorMessage = e.localizedMessage ?: "Download failed"
                    )
                }
            } finally {
                connection?.disconnect()
            }
        }
        activeJobs[task.id] = job
    }

    private fun updateTask(taskId: String, transform: (TransferTask) -> TransferTask) {
        _tasks.update { list ->
            list.map { if (it.id == taskId) transform(it) else it }
        }
    }

    fun releaseAll() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
    }
}
