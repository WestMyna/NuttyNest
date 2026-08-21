package com.nuttynest.storage.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE hollow_item ADD COLUMN original_file_id TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE hollow_item ADD COLUMN original_parent_path TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE hollow_item ADD COLUMN original_content_uri TEXT")
        db.execSQL("ALTER TABLE hollow_item ADD COLUMN origin TEXT NOT NULL DEFAULT 'FILE_SYSTEM'")
        db.execSQL("ALTER TABLE hollow_item ADD COLUMN volume_id TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE hollow_item ADD COLUMN is_directory INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE hollow_item ADD COLUMN state TEXT NOT NULL DEFAULT 'READY'")
        db.execSQL("ALTER TABLE hollow_item ADD COLUMN operation_id TEXT")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_hollow_item_operation_id ON hollow_item(operation_id)")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS analysis_run (
                type TEXT NOT NULL,
                completed_at_millis INTEGER NOT NULL,
                source_item_count INTEGER NOT NULL,
                group_count INTEGER NOT NULL,
                reclaimable_bytes INTEGER NOT NULL,
                PRIMARY KEY(type)
            )
            """.trimIndent(),
        )
    }
}
