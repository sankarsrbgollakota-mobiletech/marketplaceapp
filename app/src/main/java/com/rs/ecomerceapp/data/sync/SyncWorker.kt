package com.rs.ecomerceapp.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.rs.ecomerceapp.domain.repository.ListingRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val repository: ListingRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        repository.syncToRemote()
        repository.refreshListings()
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "sync_worker"

        fun buildRequest() = OneTimeWorkRequestBuilder<SyncWorker>()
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
