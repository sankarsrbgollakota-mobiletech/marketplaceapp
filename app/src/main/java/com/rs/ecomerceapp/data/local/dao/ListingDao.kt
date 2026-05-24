package com.rs.ecomerceapp.data.local.dao

import androidx.room.*
import com.rs.ecomerceapp.data.local.entity.ListingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ListingDao {

    @Query("SELECT * FROM listings ORDER BY createdAt DESC")
    fun getAllListings(): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE isFavorited = 1 ORDER BY createdAt DESC")
    fun getFavoriteListings(): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE id = :id")
    suspend fun getListingById(id: String): ListingEntity?

    @Query("SELECT * FROM listings WHERE id = :id")
    fun getListingByIdFlow(id: String): Flow<ListingEntity?>

    @Query("SELECT * FROM listings WHERE syncStatus != 'SYNCED'")
    suspend fun getPendingSyncListings(): List<ListingEntity>

    @Query("SELECT * FROM listings")
    suspend fun getAllListingsSnapshot(): List<ListingEntity>

    @Query("SELECT * FROM listings WHERE syncStatus = 'SYNCED' ORDER BY createdAt DESC")
    suspend fun getAllSyncedListings(): List<ListingEntity>

    @Query("SELECT COUNT(*) FROM listings WHERE syncStatus != 'SYNCED'")
    fun getPendingSyncCount(): Flow<Int>

    @Upsert
    suspend fun upsertListings(listings: List<ListingEntity>)

    @Upsert
    suspend fun upsertListing(listing: ListingEntity)

    @Query("UPDATE listings SET isFavorited = :isFavorited, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFavorite(id: String, isFavorited: Boolean, updatedAt: Long)

    @Query("UPDATE listings SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)

    @Query("UPDATE listings SET imageUrl = :url, syncStatus = 'SYNCED', updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateImageUrlAfterUpload(id: String, url: String, updatedAt: Long)

    @Query("DELETE FROM listings")
    suspend fun deleteAllListings()

    @Query("DELETE FROM listings WHERE syncStatus = 'SYNCED'")
    suspend fun deleteAllSyncedListings()

    @Transaction
    suspend fun replaceAllSyncedListings(listings: List<ListingEntity>) {
        deleteAllSyncedListings()
        if (listings.isNotEmpty()) upsertListings(listings)
    }

    @Query("DELETE FROM listings WHERE id = :id")
    suspend fun deleteListing(id: String)
}
