package com.rs.ecomerceapp.domain.model

data class SyncOperation(
    val id: Long = 0,
    val operationType: OperationType,
    val entityId: String,
    val payload: String,
    val retryCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

enum class OperationType {
    CREATE_LISTING,
    UPDATE_LISTING,
    TOGGLE_FAVORITE,
    UPLOAD_IMAGE
}
