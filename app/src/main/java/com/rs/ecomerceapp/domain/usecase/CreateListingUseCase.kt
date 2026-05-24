package com.rs.ecomerceapp.domain.usecase

import android.net.Uri
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.repository.ListingRepository
import javax.inject.Inject

class CreateListingUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(listing: Listing, imageUri: Uri?): Result<Unit> =
        repository.createListing(listing, imageUri)
}
