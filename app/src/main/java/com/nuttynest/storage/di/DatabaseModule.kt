package com.nuttynest.storage.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.nuttynest.storage.data.local.NuttyNestDatabase
import com.nuttynest.storage.data.local.MIGRATION_1_2
import com.nuttynest.storage.data.local.MIGRATION_2_3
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
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): NuttyNestDatabase = Room.databaseBuilder(
        context,
        NuttyNestDatabase::class.java,
        "nutty_nest.db",
    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
        .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
        .build()

    @Provides
    fun provideFileIndexDao(database: NuttyNestDatabase) = database.fileIndexDao()

    @Provides
    fun provideAnalysisDao(database: NuttyNestDatabase) = database.analysisDao()

    @Provides
    fun provideHollowDao(database: NuttyNestDatabase) = database.hollowDao()

    @Provides
    fun provideInsightsDao(database: NuttyNestDatabase) = database.insightsDao()

    @Provides
    fun provideSecretDao(database: NuttyNestDatabase) = database.secretDao()

    @Provides
    fun provideScanSessionDao(database: NuttyNestDatabase) = database.scanSessionDao()
}
