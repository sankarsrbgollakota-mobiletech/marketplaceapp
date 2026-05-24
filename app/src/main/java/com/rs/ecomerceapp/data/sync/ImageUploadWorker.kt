package com.rs.ecomerceapp.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.rs.ecomerceapp.data.local.dao.ListingDao
import com.rs.ecomerceapp.data.local.dao.SyncQueueDao
import com.rs.ecomerceapp.domain.model.OperationType
import com.rs.ecomerceapp.domain.model.SyncStatus

import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * Handles UPLOAD_IMAGE operations from the sync queue.
 *
 * In production this would multipart-POST the local file to a media endpoint
 * and update the entity's imageUrl with the returned CDN URL. Here we simulate
 * success after validating the file still exists on disk — the entity is
 * marked SYNCED and the image is considered "uploaded".
 */
@HiltWorker
class ImageUploadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val syncQueueDao: SyncQueueDao,
    private val listingDao: ListingDao,
    private val json: Json
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val pending = syncQueueDao.getAllPendingOps()
            .filter { it.operationType == OperationType.UPLOAD_IMAGE.name }

        if (pending.isEmpty()) return Result.success()

        var allOk = true

        for (op in pending) {
            val success = runCatching {
                val payload = json.parseToJsonElement(op.payload).jsonObject
                val localPath = payload["path"]?.jsonPrimitive?.content
                    ?: return@runCatching false

                val file = File(localPath)
                if (!file.exists()) {
                    // File gone — nothing to upload, just clean up
                    syncQueueDao.dequeueById(op.id)
                    listingDao.updateSyncStatus(op.entityId, SyncStatus.SYNCED.name)
                    return@runCatching true
                }

                // ── Simulate upload success ──────────────────────────────────
                // In a real app:
                //   val body = file.asRequestBody("image/jpeg".toMediaType())
                //   val part = MultipartBody.Part.createFormData("image", file.name, body)
                //   val response = apiService.uploadImage(entityId = op.entityId, image = part)
                //   val remoteUrl = response.body()?.url ?: return@runCatching false
                //   listingDao.updateImageUrlAfterUpload(op.entityId, remoteUrl, System.currentTimeMillis())
                // ──────────────────────────────────────────────────────────────

                // Simulate: mark the entity as synced
                listingDao.updateSyncStatus(op.entityId, SyncStatus.SYNCED.name)
                syncQueueDao.dequeueById(op.id)
                true
            }.getOrElse { false }

            if (!success) {
                syncQueueDao.incrementRetry(op.id)
                allOk = false
            }
        }

        return if (allOk) Result.success() else Result.retry()
    }

    companion object {
        const val WORK_NAME = "image_upload_worker"

        fun buildRequest() = OneTimeWorkRequestBuilder<ImageUploadWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                java.util.concurrent.TimeUnit.MILLISECONDS
            )
            .build()
    }
}
