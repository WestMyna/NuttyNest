package com.nuttynest.storage.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.nuttynest.storage.data.local.dao.AnalysisDao
import com.nuttynest.storage.data.local.dao.FileIndexDao
import com.nuttynest.storage.data.local.dao.HollowDao
import com.nuttynest.storage.data.local.dao.InsightsDao
import com.nuttynest.storage.data.local.dao.ScanSessionDao
import com.nuttynest.storage.data.local.dao.SecretDao
import com.nuttynest.storage.data.local.entity.FileHashEntity
import com.nuttynest.storage.data.local.entity.FileIndexEntity
import com.nuttynest.storage.data.local.entity.AnalysisRunEntity
import com.nuttynest.storage.data.local.entity.HollowItemEntity
import com.nuttynest.storage.data.local.entity.ImagePHashEntity
import com.nuttynest.storage.data.local.entity.ScanSessionEntity
import com.nuttynest.storage.data.local.entity.SecretItemEntity
import com.nuttynest.storage.data.local.entity.StorageSnapshotEntity
import com.nuttynest.storage.data.local.entity.SuggestionStatEntity

@Database(
    entities = [
        FileIndexEntity::class,
        FileHashEntity::class,
        ImagePHashEntity::class,
        AnalysisRunEntity::class,
        HollowItemEntity::class,
        StorageSnapshotEntity::class,
        SecretItemEntity::class,
        SuggestionStatEntity::class,
        ScanSessionEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class NuttyNestDatabase : RoomDatabase() {
    abstract fun fileIndexDao(): FileIndexDao
    abstract fun analysisDao(): AnalysisDao
    abstract fun hollowDao(): HollowDao
    abstract fun insightsDao(): InsightsDao
    abstract fun secretDao(): SecretDao
    abstract fun scanSessionDao(): ScanSessionDao
}
