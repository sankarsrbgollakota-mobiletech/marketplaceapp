package com.rs.ecomerceapp.domain.usecase

import com.rs.ecomerceapp.domain.repository.ListingRepository
import com.rs.ecomerceapp.util.NetworkMonitor
import javax.inject.Inject

class SyncNowUseCase @Inject constructor(
    private val repository: ListingRepository,
    private val networkMonitor: NetworkMonitor
) {
    suspend operator fun invoke(): Result<Unit> {
        if (!networkMonitor.isConnected()) return Result.success(Unit)
        return runCatching {
            repository.syncToRemote().getOrThrow()
            repository.refreshListings().getOrThrow()
        }
    }
}
