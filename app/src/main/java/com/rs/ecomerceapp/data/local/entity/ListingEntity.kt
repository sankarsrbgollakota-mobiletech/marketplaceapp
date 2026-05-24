package com.rs.ecomerceapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.model.SyncStatus

@Entity(tableName = "listings")
data class ListingEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val price: Double,
    val imageUrl: String?,
    val localImagePath: String?,
    val thumbnailPath: String?,
    val category: String,
    val sellerName: String,
    val location: String,
    val isFavorited: Boolean = false,
    val syncStatus: String = SyncStatus.SYNCED.name,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

fun ListingEntity.toDomain() = Listing(
    id = id,
    title = title.takeIf { it.isNotBlank() } ?: "Untitled",
    description = description.orEmpty(),
    price = price.takeIf { it.isFinite() && it >= 0 } ?: 0.0,
    imageUrl = imageUrl?.takeIf { it.isNotBlank() },
    localImagePath = localImagePath?.takeIf { it.isNotBlank() },
    thumbnailPath = thumbnailPath?.takeIf { it.isNotBlank() },
    category = category.takeIf { it.isNotBlank() } ?: "OTHER",
    sellerName = sellerName.takeIf { it.isNotBlank() } ?: "Unknown",
    location = location.takeIf { it.isNotBlank() } ?: "Unknown",
    isFavorited = isFavorited,
    syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.SYNCED),
    updatedAt = updatedAt,
    createdAt = createdAt
)

fun Listing.toEntity() = ListingEntity(
    id = id,
    title = title,
    description = description,
    price = price,
    imageUrl = imageUrl,
    localImagePath = localImagePath,
    thumbnailPath = thumbnailPath,
    category = category,
    sellerName = sellerName,
    location = location,
    isFavorited = isFavorited,
    syncStatus = syncStatus.name,
    updatedAt = updatedAt,
    createdAt = createdAt
)
