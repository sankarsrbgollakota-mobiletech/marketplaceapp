package com.rs.ecomerceapp.domain.usecase

import com.rs.ecomerceapp.domain.repository.ListingRepository
import javax.inject.Inject

class RefreshListingsUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(): Result<Unit> = repository.refreshListings()
}
