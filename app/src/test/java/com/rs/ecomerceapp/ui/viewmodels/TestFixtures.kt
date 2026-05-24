package com.rs.ecomerceapp.ui.viewmodels

import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.model.SyncStatus

fun fakeListing(
    id: String = "listing-1",
    title: String = "Test Listing",
    description: String = "A great item",
    price: Double = 99.99,
    sellerName: String = "Alice",
    location: String = "Mumbai",
    category: String = "OTHER",
    isFavorited: Boolean = false,
    syncStatus: SyncStatus = SyncStatus.SYNCED,
    imageUrl: String? = null,
    localImagePath: String? = null,
    thumbnailPath: String? = null
) = Listing(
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
    syncStatus = syncStatus
)
