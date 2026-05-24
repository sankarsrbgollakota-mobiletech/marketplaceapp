package com.rs.ecomerceapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.rs.ecomerceapp.data.local.dao.ListingDao
import com.rs.ecomerceapp.data.local.dao.SyncQueueDao
import com.rs.ecomerceapp.data.local.entity.ListingEntity
import com.rs.ecomerceapp.data.local.entity.SyncQueueEntity

@Database(
    entities = [ListingEntity::class, SyncQueueEntity::class],
    version = 2,
    exportSchema = false
)
abstract class MarketplaceDatabase : RoomDatabase() {
    abstract fun listingDao(): ListingDao
    abstract fun syncQueueDao(): SyncQueueDao
}
