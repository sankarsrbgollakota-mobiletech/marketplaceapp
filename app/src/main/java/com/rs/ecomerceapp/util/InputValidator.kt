package com.rs.ecomerceapp.util

object InputValidator {
    const val MAX_TITLE_LEN = 100
    const val MAX_DESCRIPTION_LEN = 1_000
    const val MAX_SELLER_NAME_LEN = 60
    const val MAX_LOCATION_LEN = 100
    const val MAX_PRICE = 10_000_000.0

    private val HTML_TAG_REGEX = Regex("<[^>]*>")

    /** Strip HTML tags and trim whitespace. */
    fun sanitize(raw: String): String = raw.trim().replace(HTML_TAG_REGEX, "")

    /** Returns null if valid, or an error message string. */
    fun validateTitle(value: String): String? = when {
        value.isBlank() -> "Title is required"
        value.length > MAX_TITLE_LEN -> "Title must be $MAX_TITLE_LEN characters or fewer"
        else -> null
    }

    fun validateDescription(value: String): String? = when {
        value.isBlank() -> "Description is required"
        value.length > MAX_DESCRIPTION_LEN -> "Description must be $MAX_DESCRIPTION_LEN characters or fewer"
        else -> null
    }

    fun validatePrice(value: String): String? {
        val price = value.toDoubleOrNull()
        return when {
            value.isBlank() -> "Price is required"
            price == null -> "Enter a valid number"
            price <= 0.0 -> "Price must be greater than 0"
            price > MAX_PRICE -> "Price exceeds the maximum allowed value"
            else -> null
        }
    }

    fun validateSellerName(value: String): String? = when {
        value.isBlank() -> "Seller name is required"
        value.length > MAX_SELLER_NAME_LEN -> "Seller name must be $MAX_SELLER_NAME_LEN characters or fewer"
        else -> null
    }

    fun validateLocation(value: String): String? = when {
        value.isBlank() -> "Location is required"
        value.length > MAX_LOCATION_LEN -> "Location must be $MAX_LOCATION_LEN characters or fewer"
        else -> null
    }

    fun isFormValid(
        title: String,
        description: String,
        priceText: String,
        sellerName: String,
        location: String
    ) = validateTitle(title) == null &&
        validateDescription(description) == null &&
        validatePrice(priceText) == null &&
        validateSellerName(sellerName) == null &&
        validateLocation(location) == null
}