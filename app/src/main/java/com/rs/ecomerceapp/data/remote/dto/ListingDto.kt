package com.rs.ecomerceapp.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ListingDto(
    val id: String? = null,
    val title: String? = null,
    val description: String? = null,
    val price: Double? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    val category: String? = null,
    @SerialName("seller_name") val sellerName: String? = null,
    val location: String? = null,
    @SerialName("updated_at") val updatedAt: Long? = null,
    @SerialName("created_at") val createdAt: Long? = null,
    @SerialName("is_favorited") val isFavorited: Boolean = false
)


