package com.rs.ecomerceapp.di

import android.content.Context
import androidx.room.Room
import com.rs.ecomerceapp.data.local.MarketplaceDatabase
import com.rs.ecomerceapp.data.local.dao.ListingDao
import com.rs.ecomerceapp.data.local.dao.SyncQueueDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MarketplaceDatabase =
        Room.databaseBuilder(context, MarketplaceDatabase::class.java, "marketplace.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideListingDao(db: MarketplaceDatabase): ListingDao = db.listingDao()

    @Provides
    fun provideSyncQueueDao(db: MarketplaceDatabase): SyncQueueDao = db.syncQueueDao()
}
