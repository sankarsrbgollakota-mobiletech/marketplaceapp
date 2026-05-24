package com.rs.ecomerceapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rs.ecomerceapp.domain.model.OperationType
import com.rs.ecomerceapp.domain.model.SyncOperation

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val operationType: String,
    val entityId: String,
    val payload: String,
    val retryCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

fun SyncQueueEntity.toDomain() = SyncOperation(
    id = id,
    operationType = OperationType.valueOf(operationType),
    entityId = entityId,
    payload = payload,
    retryCount = retryCount,
    createdAt = createdAt
)

fun SyncOperation.toEntity() = SyncQueueEntity(
    id = id,
    operationType = operationType.name,
    entityId = entityId,
    payload = payload,
    retryCount = retryCount,
    createdAt = createdAt
)
