package com.rs.ecomerceapp.domain.usecase

import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.repository.ListingRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetListingUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    operator fun invoke(id: String): Flow<Listing?> = repository.getListing(id)
}
