package com.rs.ecomerceapp.domain.repository

import android.net.Uri
import com.rs.ecomerceapp.domain.model.Listing
import kotlinx.coroutines.flow.Flow

interface ListingRepository {
    fun getListings(): Flow<List<Listing>>
    fun getFavorites(): Flow<List<Listing>>
    fun getListing(id: String): Flow<Listing?>
    fun getPendingSyncCount(): Flow<Int>
    suspend fun refreshListings(): Result<Unit>
    suspend fun createListing(listing: Listing, imageUri: Uri?): Result<Unit>
    suspend fun updateListing(listing: Listing, imageUri: Uri?): Result<Unit>
    suspend fun toggleFavorite(id: String, isFavorited: Boolean): Result<Unit>
    suspend fun syncToRemote(): Result<Unit>
}
