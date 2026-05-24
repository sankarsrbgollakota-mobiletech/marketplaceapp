package com.rs.ecomerceapp.data.mapper

import com.rs.ecomerceapp.data.local.entity.ListingEntity
import com.rs.ecomerceapp.data.remote.dto.ListingDto
import com.rs.ecomerceapp.domain.model.SyncStatus
import kotlin.text.trim

fun ListingEntity.toDto() = ListingDto(
    id = id,
    title = title,
    description = description,
    price = price,
    imageUrl = imageUrl,
    category = category,
    sellerName = sellerName,
    location = location,
    updatedAt = updatedAt,
    createdAt = createdAt,
    isFavorited = isFavorited
)

fun ListingDto.toEntity(
    isFavorited: Boolean = this.isFavorited,
    localImagePath: String? = null,
    thumbnailPath: String? = null
): ListingEntity? {
    val safeId = id?.takeIf { it.isNotBlank() } ?: return null
    return ListingEntity(
        id = safeId,
        title = title?.trim()?.takeIf { it.isNotBlank() } ?: "Untitled",
        description = description?.trim() ?: "",
        price = price?.takeIf { it.isFinite() && it >= 0 } ?: 0.0,
        imageUrl = imageUrl?.takeIf { it.isNotBlank() },
        localImagePath = localImagePath?.takeIf { it.isNotBlank() },
        thumbnailPath = thumbnailPath?.takeIf { it.isNotBlank() },
        category = category?.trim()?.takeIf { it.isNotBlank() } ?: "OTHER",
        sellerName = sellerName?.trim()?.takeIf { it.isNotBlank() } ?: "Unknown",
        location = location?.trim()?.takeIf { it.isNotBlank() } ?: "Unknown",
        isFavorited = isFavorited,
        syncStatus = SyncStatus.SYNCED.name,
        updatedAt = updatedAt ?: System.currentTimeMillis(),
        createdAt = createdAt ?: System.currentTimeMillis()
    )
}