package com.rs.ecomerceapp.domain.usecase

import com.rs.ecomerceapp.domain.repository.ListingRepository
import javax.inject.Inject

class ToggleFavoriteUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(id: String, isFavorited: Boolean): Result<Unit> =
        repository.toggleFavorite(id, isFavorited)
}
