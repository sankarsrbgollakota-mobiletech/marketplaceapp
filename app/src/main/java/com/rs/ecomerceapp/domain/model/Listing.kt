package com.rs.ecomerceapp.domain.model

data class Listing(
    val id: String,
    val title: String,
    val description: String,
    val price: Double,
    val imageUrl: String?,          // Remote URL (from JSON / server)
    val localImagePath: String?,    // Full-res local file path
    val thumbnailPath: String?,     // 200px compressed thumbnail
    val category: String,
    val sellerName: String,
    val location: String,
    val isFavorited: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
) {
    /** Best image source: thumbnail → full local → remote URL */
    val displayImageSource: String?
        get() = thumbnailPath ?: localImagePath ?: imageUrl
}

enum class Category(val displayName: String) {
    ELECTRONICS("Electronics"),
    CLOTHING("Clothing"),
    FURNITURE("Furniture"),
    VEHICLES("Vehicles"),
    BOOKS("Books"),
    OTHER("Other");

    companion object {
        fun fromString(value: String) = entries.find { it.name == value } ?: OTHER
    }
}
