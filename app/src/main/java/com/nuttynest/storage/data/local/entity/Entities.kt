package com.nuttynest.storage.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "file_index",
    indices = [
        Index(value = ["path"], unique = true),
        Index(value = ["parent_path"]),
        Index(value = ["category", "size_bytes"]),
        Index(value = ["volume_id", "last_seen_scan_id"]),
    ],
)
data class FileIndexEntity(
    @PrimaryKey val id: String,
    val path: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "parent_path") val parentPath: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "mime_type") val mimeType: String?,
    val category: String,
    @ColumnInfo(name = "last_modified_millis") val lastModifiedMillis: Long,
    @ColumnInfo(name = "volume_id") val volumeId: String,
    @ColumnInfo(name = "is_directory") val isDirectory: Boolean,
    @ColumnInfo(name = "content_uri") val contentUri: String?,
    val origin: String,
    @ColumnInfo(name = "last_seen_scan_id") val lastSeenScanId: String,
)

@Entity(tableName = "file_hash")
data class FileHashEntity(
    @PrimaryKey @ColumnInfo(name = "file_id") val fileId: String,
    @ColumnInfo(name = "sample_hash") val sampleHash: String,
    @ColumnInfo(name = "full_hash") val fullHash: String?,
    @ColumnInfo(name = "file_size") val fileSize: Long,
    @ColumnInfo(name = "last_modified_millis") val lastModifiedMillis: Long,
    @ColumnInfo(name = "computed_at_millis") val computedAtMillis: Long,
)

@Entity(tableName = "image_phash")
data class ImagePHashEntity(
    @PrimaryKey @ColumnInfo(name = "file_id") val fileId: String,
    val phash: Long,
    val width: Int,
    val height: Int,
    val sharpness: Double,
    @ColumnInfo(name = "histogram_signature") val histogramSignature: String?,
    @ColumnInfo(name = "file_size") val fileSize: Long,
    @ColumnInfo(name = "last_modified_millis") val lastModifiedMillis: Long,
)

/**
 * A completed local analysis run. Hash rows alone cannot represent a successful
 * zero-result analysis, so top-level pages observe this table instead of guessing
 * from cached hashes or keeping feature-local UI state.
 */
@Entity(tableName = "analysis_run")
data class AnalysisRunEntity(
    @PrimaryKey val type: String,
    @ColumnInfo(name = "completed_at_millis") val completedAtMillis: Long,
    @ColumnInfo(name = "source_item_count") val sourceItemCount: Int,
    @ColumnInfo(name = "group_count") val groupCount: Int,
    @ColumnInfo(name = "reclaimable_bytes") val reclaimableBytes: Long,
)

@Entity(
    tableName = "hollow_item",
    indices = [
        Index(value = ["expire_at_millis"]),
        Index(value = ["original_path"]),
        Index(value = ["operation_id"]),
    ],
)
data class HollowItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "original_file_id") val originalFileId: String,
    @ColumnInfo(name = "original_path") val originalPath: String,
    @ColumnInfo(name = "original_parent_path") val originalParentPath: String,
    @ColumnInfo(name = "original_content_uri") val originalContentUri: String?,
    val origin: String,
    @ColumnInfo(name = "volume_id") val volumeId: String,
    @ColumnInfo(name = "hollow_path") val hollowPath: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "mime_type") val mimeType: String?,
    @ColumnInfo(name = "is_directory") val isDirectory: Boolean,
    @ColumnInfo(name = "deleted_at_millis") val deletedAtMillis: Long,
    @ColumnInfo(name = "expire_at_millis") val expireAtMillis: Long?,
    @ColumnInfo(name = "source_feature") val sourceFeature: String,
    val state: String,
    @ColumnInfo(name = "operation_id") val operationId: String?,
)

@Entity(tableName = "storage_snapshot")
data class StorageSnapshotEntity(
    @PrimaryKey @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "total_bytes") val totalBytes: Long,
    @ColumnInfo(name = "used_bytes") val usedBytes: Long,
    @ColumnInfo(name = "category_json") val categoryJson: String,
    @ColumnInfo(name = "captured_at_millis") val capturedAtMillis: Long,
)

@Entity(tableName = "secret_item")
data class SecretItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "encrypted_name") val encryptedName: ByteArray,
    @ColumnInfo(name = "encrypted_metadata") val encryptedMetadata: ByteArray,
    @ColumnInfo(name = "encrypted_path") val encryptedPath: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "mime_type") val mimeType: String?,
    @ColumnInfo(name = "added_at_millis") val addedAtMillis: Long,
)

@Entity(tableName = "suggestion_stat")
data class SuggestionStatEntity(
    @PrimaryKey val type: String,
    @ColumnInfo(name = "shown_count") val shownCount: Int,
    @ColumnInfo(name = "accepted_count") val acceptedCount: Int,
    @ColumnInfo(name = "ignored_count") val ignoredCount: Int,
    @ColumnInfo(name = "snoozed_until_millis") val snoozedUntilMillis: Long?,
)

@Entity(
    tableName = "scan_session",
    indices = [Index(value = ["updated_at_millis"])],
)
data class ScanSessionEntity(
    @PrimaryKey val id: String,
    val state: String,
    @ColumnInfo(name = "started_at_millis") val startedAtMillis: Long,
    @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
    @ColumnInfo(name = "discovered_count") val discoveredCount: Long,
    @ColumnInfo(name = "indexed_count") val indexedCount: Long,
    @ColumnInfo(name = "current_location") val currentLocation: String?,
    @ColumnInfo(name = "error_message") val errorMessage: String?,
)
