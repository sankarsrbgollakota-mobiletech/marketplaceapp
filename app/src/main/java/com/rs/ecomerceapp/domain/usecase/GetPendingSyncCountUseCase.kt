package com.rs.ecomerceapp.domain.usecase

import com.rs.ecomerceapp.domain.repository.ListingRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetPendingSyncCountUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    operator fun invoke(): Flow<Int> = repository.getPendingSyncCount()
}
