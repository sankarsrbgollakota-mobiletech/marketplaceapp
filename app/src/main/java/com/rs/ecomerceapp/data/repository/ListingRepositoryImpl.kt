package com.rs.ecomerceapp.data.repository

import android.net.Uri
import com.rs.ecomerceapp.data.local.dao.ListingDao
import com.rs.ecomerceapp.data.local.dao.SyncQueueDao
import com.rs.ecomerceapp.data.local.entity.ListingEntity
import com.rs.ecomerceapp.data.local.entity.SyncQueueEntity
import com.rs.ecomerceapp.data.local.entity.toDomain
import com.rs.ecomerceapp.data.local.entity.toEntity
import com.rs.ecomerceapp.data.mapper.toDto
import com.rs.ecomerceapp.data.mapper.toEntity
import com.rs.ecomerceapp.data.remote.api.LocalJsonDataSource
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.model.OperationType
import com.rs.ecomerceapp.domain.model.SyncStatus
import com.rs.ecomerceapp.domain.repository.ListingRepository
import com.rs.ecomerceapp.util.ImageManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject

class ListingRepositoryImpl @Inject constructor(
    private val listingDao: ListingDao,
    private val syncQueueDao: SyncQueueDao,
    private val jsonDataSource: LocalJsonDataSource,
    private val imageManager: ImageManager,
    private val json: Json
) : ListingRepository {

    override fun getListings(): Flow<List<Listing>> =
        listingDao.getAllListings()
            .map { it.map(ListingEntity::toDomain) }
            .distinctUntilChanged()

    override fun getFavorites(): Flow<List<Listing>> =
        listingDao.getFavoriteListings()
            .map { it.map(ListingEntity::toDomain) }
            .distinctUntilChanged()

    override fun getListing(id: String): Flow<Listing?> =
        listingDao.getListingByIdFlow(id).map { it?.toDomain() }

    override fun getPendingSyncCount(): Flow<Int> = listingDao.getPendingSyncCount()

    override suspend fun refreshListings(): Result<Unit> = runCatching {
        if (jsonDataSource.shouldClearDb()) {
            listingDao.deleteAllListings()
            jsonDataSource.markDbCleared()
        }
        val remoteListings = jsonDataSource.getListings()
        // Snapshot ALL local rows before deletion so favorite state is never lost
        val allLocals = listingDao.getAllListingsSnapshot().associateBy { it.id }
        val pendingLocals = allLocals.values
            .filter { it.syncStatus != SyncStatus.SYNCED.name }
            .associateBy { it.id }
        val merged = remoteListings.mapNotNull { dto ->
            val local = pendingLocals[dto.id]
            if (local != null && (local.syncStatus == SyncStatus.PENDING_CREATE.name ||
                        local.syncStatus == SyncStatus.PENDING_UPDATE.name)) {
                local
            } else {
                dto.toEntity(
                    isFavorited = allLocals[dto.id]?.isFavorited ?: dto.isFavorited,
                    localImagePath = allLocals[dto.id]?.localImagePath,
                    thumbnailPath = allLocals[dto.id]?.thumbnailPath
                )
            }
        }
        // Single transaction: delete + insert happen atomically so the Flow emits only once
        listingDao.replaceAllSyncedListings(merged)
    }

    override suspend fun createListing(listing: Listing, imageUri: Uri?): Result<Unit> = runCatching {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        var localImagePath: String? = listing.localImagePath
        var thumbnailPath: String? = listing.thumbnailPath

        if (imageUri != null) {
            imageManager.saveImage(imageUri).onSuccess { (full, thumb) ->
                localImagePath = full
                thumbnailPath = thumb
            }
        }

        val syncStatus = if (localImagePath != null) SyncStatus.PENDING_IMAGE else SyncStatus.PENDING_CREATE
        val newListing = listing.copy(
            id = id,
            localImagePath = localImagePath,
            thumbnailPath = thumbnailPath,
            syncStatus = syncStatus,
            updatedAt = now,
            createdAt = now
        )
        listingDao.upsertListing(newListing.toEntity())

        @Serializable
        data class CreatePayload(
            val title: String, val description: String, val price: Double,
            val imageUrl: String?, val category: String,
            val sellerName: String, val location: String,
            val localImagePath: String?
        )
        syncQueueDao.enqueue(
            SyncQueueEntity(
                operationType = OperationType.CREATE_LISTING.name,
                entityId = id,
                payload = json.encodeToString(
                    CreatePayload(
                        listing.title, listing.description, listing.price,
                        listing.imageUrl, listing.category,
                        listing.sellerName, listing.location, localImagePath
                    )
                )
            )
        )

        localImagePath?.let { path ->
            syncQueueDao.enqueue(
                SyncQueueEntity(
                    operationType = OperationType.UPLOAD_IMAGE.name,
                    entityId = id,
                    payload = """{"path":"${path.replace("\\", "\\\\")}"}"""
                )
            )
        }
    }

    override suspend fun updateListing(listing: Listing, imageUri: Uri?): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        var localImagePath = listing.localImagePath
        var thumbnailPath = listing.thumbnailPath

        if (imageUri != null) {
            imageManager.saveImage(imageUri).onSuccess { (full, thumb) ->
                localImagePath = full
                thumbnailPath = thumb
            }
        }

        val updated = listing.copy(
            localImagePath = localImagePath,
            thumbnailPath = thumbnailPath,
            syncStatus = SyncStatus.PENDING_UPDATE,
            updatedAt = now
        )
        listingDao.upsertListing(updated.toEntity())

        @Serializable
        data class UpdatePayload(
            val title: String, val description: String, val price: Double,
            val imageUrl: String?, val category: String,
            val sellerName: String, val location: String,
            val localImagePath: String?
        )
        syncQueueDao.enqueue(
            SyncQueueEntity(
                operationType = OperationType.UPDATE_LISTING.name,
                entityId = listing.id,
                payload = json.encodeToString(
                    UpdatePayload(
                        listing.title, listing.description, listing.price,
                        listing.imageUrl, listing.category,
                        listing.sellerName, listing.location, localImagePath
                    )
                )
            )
        )
    }

    override suspend fun toggleFavorite(id: String, isFavorited: Boolean): Result<Unit> = runCatching {
        listingDao.updateFavorite(id, isFavorited, System.currentTimeMillis())
        syncQueueDao.enqueue(
            SyncQueueEntity(
                operationType = OperationType.TOGGLE_FAVORITE.name,
                entityId = id,
                payload = """{"is_favorited":$isFavorited}"""
            )
        )
    }

    override suspend fun syncToRemote(): Result<Unit> = runCatching {
        // On fresh install wipe stale DB rows and the JSON file before syncing anything
        if (jsonDataSource.shouldClearDb()) {
            listingDao.deleteAllListings()
            syncQueueDao.clearAll()
            jsonDataSource.saveListings(emptyList())
            jsonDataSource.markDbCleared()
            return@runCatching
        }
        val pending = syncQueueDao.getAllPendingOps()
        for (op in pending) {
            when (OperationType.valueOf(op.operationType)) {
                OperationType.CREATE_LISTING,
                OperationType.UPDATE_LISTING -> {
                    listingDao.updateSyncStatus(op.entityId, SyncStatus.SYNCED.name)
                    syncQueueDao.dequeueById(op.id)
                }
                OperationType.TOGGLE_FAVORITE -> {
                    syncQueueDao.dequeueById(op.id)
                }
                OperationType.UPLOAD_IMAGE -> Unit
            }
        }
        val synced = listingDao.getAllSyncedListings()
        jsonDataSource.saveListings(synced.map { it.toDto() })
    }
}
