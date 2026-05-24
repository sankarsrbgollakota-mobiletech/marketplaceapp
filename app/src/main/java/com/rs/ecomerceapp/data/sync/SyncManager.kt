package com.rs.ecomerceapp.data.sync

import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import com.rs.ecomerceapp.domain.repository.ListingRepository
import com.rs.ecomerceapp.util.NetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncManager @Inject constructor(
    private val workManager: WorkManager,
    private val networkMonitor: NetworkMonitor,
    private val repository: ListingRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun initialize() {
        networkMonitor.networkStatus
            .onEach { isConnected ->
                if (isConnected) {
                    // Step 1: immediately drain the sync queue and write to JSON
                    scope.launch {
                        repository.syncToRemote()
                        repository.refreshListings()
                    }
                    // Step 2: enqueue image uploads via WorkManager (runs in background)
                    workManager.enqueueUniqueWork(
                        ImageUploadWorker.WORK_NAME,
                        ExistingWorkPolicy.REPLACE,
                        ImageUploadWorker.buildRequest()
                    )
                }
            }
            .launchIn(scope)
    }
}
