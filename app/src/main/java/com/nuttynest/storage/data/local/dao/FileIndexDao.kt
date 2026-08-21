package com.nuttynest.storage.data.local.dao

import androidx.paging.PagingSource
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.nuttynest.storage.data.local.entity.FileIndexEntity
import kotlinx.coroutines.flow.Flow

data class CategoryAggregateRow(
    val category: String,
    val bytes: Long,
    @ColumnInfo(name = "item_count") val itemCount: Int,
)

data class FeatureAggregateRow(
    @ColumnInfo(name = "big_file_count") val bigFileCount: Int,
    @ColumnInfo(name = "big_file_bytes") val bigFileBytes: Long,
    @ColumnInfo(name = "apk_count") val apkCount: Int,
    @ColumnInfo(name = "apk_bytes") val apkBytes: Long,
    @ColumnInfo(name = "download_count") val downloadCount: Int,
    @ColumnInfo(name = "download_bytes") val downloadBytes: Long,
)

@Dao
interface FileIndexDao {
    @Query(
        """
        SELECT
          COALESCE(SUM(CASE WHEN is_directory = 0 AND size_bytes >= :bigFileMinimumBytes THEN 1 ELSE 0 END), 0) AS big_file_count,
          COALESCE(SUM(CASE WHEN is_directory = 0 AND size_bytes >= :bigFileMinimumBytes THEN size_bytes ELSE 0 END), 0) AS big_file_bytes,
          COALESCE(SUM(CASE WHEN is_directory = 0 AND category = 'APK' THEN 1 ELSE 0 END), 0) AS apk_count,
          COALESCE(SUM(CASE WHEN is_directory = 0 AND category = 'APK' THEN size_bytes ELSE 0 END), 0) AS apk_bytes,
          COALESCE(SUM(CASE WHEN is_directory = 0 AND (parent_path LIKE '%/Download%' OR parent_path LIKE '%/Downloads%' OR parent_path LIKE '%3ADownload%' OR parent_path LIKE '%3ADownloads%') THEN 1 ELSE 0 END), 0) AS download_count,
          COALESCE(SUM(CASE WHEN is_directory = 0 AND (parent_path LIKE '%/Download%' OR parent_path LIKE '%/Downloads%' OR parent_path LIKE '%3ADownload%' OR parent_path LIKE '%3ADownloads%') THEN size_bytes ELSE 0 END), 0) AS download_bytes
        FROM file_index
        """,
    )
    fun observeFeatureAggregate(bigFileMinimumBytes: Long): Flow<FeatureAggregateRow>

    @Query(
        """
        SELECT category, COALESCE(SUM(size_bytes), 0) AS bytes, COUNT(*) AS item_count
        FROM file_index
        WHERE is_directory = 0
        GROUP BY category
        """,
    )
    fun observeCategoryAggregates(): Flow<List<CategoryAggregateRow>>

    @Query(
        """
        SELECT category, COALESCE(SUM(size_bytes), 0) AS bytes, COUNT(*) AS item_count
        FROM file_index
        WHERE is_directory = 0
        GROUP BY category
        """,
    )
    suspend fun categoryAggregates(): List<CategoryAggregateRow>

    @Query(
        """
        SELECT * FROM file_index
        WHERE category = :category AND is_directory = 0
          AND (:pathHint IS NULL OR parent_path LIKE '%' || :pathHint || '%')
        ORDER BY last_modified_millis DESC, display_name COLLATE NOCASE
        """,
    )
    fun pageByCategory(category: String, pathHint: String?): PagingSource<Int, FileIndexEntity>

    @Query(
        """
        SELECT * FROM file_index
        WHERE category = :category AND is_directory = 0
        ORDER BY last_modified_millis DESC, display_name COLLATE NOCASE
        """,
    )
    fun observeByCategory(category: String): Flow<List<FileIndexEntity>>

    @Query(
        """
        SELECT * FROM file_index
        WHERE is_directory = 0 AND size_bytes = 0
          AND LOWER(display_name) NOT IN ('.nomedia', '.keep', '.gitkeep')
          AND LOWER(display_name) NOT LIKE '%.lock'
        ORDER BY parent_path COLLATE NOCASE, display_name COLLATE NOCASE
        """,
    )
    fun observeEmptyFiles(): Flow<List<FileIndexEntity>>

    @Query(
        """
        SELECT directory.* FROM file_index AS directory
        WHERE directory.is_directory = 1
          AND directory.origin != 'MEDIA_STORE'
          AND directory.path NOT LIKE '%/Android'
          AND directory.path NOT LIKE '%/Android/%'
          AND directory.path NOT LIKE '%/.thumbnails'
          AND directory.path NOT LIKE '%/.thumbnails/%'
          AND NOT EXISTS (
            SELECT 1 FROM file_index AS child
            WHERE child.parent_path = directory.path
          )
        ORDER BY directory.path COLLATE NOCASE
        """,
    )
    fun observeEmptyDirectories(): Flow<List<FileIndexEntity>>

    @Query(
        """
        SELECT * FROM file_index
        WHERE is_directory = 0 AND (
          parent_path LIKE '%/Download%' OR
          parent_path LIKE '%/Downloads%' OR
          parent_path LIKE '%3ADownload%' OR
          parent_path LIKE '%3ADownloads%' OR
          parent_path LIKE '%/WeiXin%' OR
          parent_path LIKE '%/QQfile_recv%' OR
          parent_path LIKE '%/MicroMsg/Download%'
        )
        ORDER BY last_modified_millis ASC, size_bytes DESC
        """,
    )
    fun observeDownloadCandidates(): Flow<List<FileIndexEntity>>

    @Query(
        """
        SELECT child.* FROM file_index AS child
        WHERE NOT EXISTS (
          SELECT 1 FROM file_index AS parent
          WHERE parent.path = child.parent_path AND parent.is_directory = 1
        )
        ORDER BY child.is_directory DESC, child.display_name COLLATE NOCASE
        """,
    )
    fun pageRoots(): PagingSource<Int, FileIndexEntity>

    @Query(
        """
        SELECT child.* FROM file_index AS child
        WHERE child.is_directory = 1 AND NOT EXISTS (
          SELECT 1 FROM file_index AS parent
          WHERE parent.path = child.parent_path AND parent.is_directory = 1
        )
        ORDER BY child.display_name COLLATE NOCASE
        """,
    )
    fun pageRootDirectories(): PagingSource<Int, FileIndexEntity>

    @Query(
        """
        SELECT * FROM file_index
        WHERE parent_path = :parentPath
        ORDER BY is_directory DESC, display_name COLLATE NOCASE
        """,
    )
    fun pageByParent(parentPath: String): PagingSource<Int, FileIndexEntity>

    @Query(
        """
        SELECT * FROM file_index
        WHERE parent_path = :parentPath AND is_directory = 1
        ORDER BY display_name COLLATE NOCASE
        """,
    )
    fun pageDirectoriesByParent(parentPath: String): PagingSource<Int, FileIndexEntity>

    @Query(
        """
        SELECT * FROM file_index
        WHERE is_directory = 0
          AND display_name LIKE '%' || :text || '%' ESCAPE '\'
          AND (:category IS NULL OR category = :category)
        ORDER BY last_modified_millis DESC, display_name COLLATE NOCASE
        """,
    )
    fun search(text: String, category: String?): PagingSource<Int, FileIndexEntity>

    @Query(
        """
        SELECT * FROM file_index
        WHERE is_directory = 0 AND size_bytes >= :minimumBytes
        ORDER BY size_bytes DESC, display_name COLLATE NOCASE
        """,
    )
    fun pageLargeFiles(minimumBytes: Long): PagingSource<Int, FileIndexEntity>

    @Query("SELECT * FROM file_index WHERE id IN (:ids)")
    suspend fun getByIds(ids: Collection<String>): List<FileIndexEntity>

    @Query("SELECT * FROM file_index WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FileIndexEntity?

    @Query("SELECT * FROM file_index WHERE path = :path LIMIT 1")
    suspend fun getByPath(path: String): FileIndexEntity?

    @Query("SELECT * FROM file_index WHERE parent_path = :parentPath")
    suspend fun getChildren(parentPath: String): List<FileIndexEntity>

    @Query(
        """
        SELECT * FROM file_index
        WHERE is_directory = 0 AND size_bytes > 0 AND category IN (:categories)
        ORDER BY size_bytes, last_modified_millis DESC
        """,
    )
    suspend fun filesForDuplicateAnalysis(categories: Collection<String>): List<FileIndexEntity>

    @Query(
        """
        SELECT * FROM file_index
        WHERE is_directory = 0 AND size_bytes > 0 AND category = 'IMAGE'
        ORDER BY last_modified_millis DESC
        """,
    )
    suspend fun imagesForAnalysis(): List<FileIndexEntity>

    @Query("DELETE FROM file_index WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: Collection<String>)

    @Query(
        """
        SELECT * FROM file_index
        WHERE is_directory = 1 AND display_name LIKE '%' || :nameHint || '%' COLLATE NOCASE
        ORDER BY LENGTH(path), display_name COLLATE NOCASE
        LIMIT 1
        """,
    )
    suspend fun findDirectory(nameHint: String): FileIndexEntity?

    @Upsert
    suspend fun upsertAll(files: List<FileIndexEntity>)

    @Query(
        """
        DELETE FROM file_index
        WHERE volume_id = :volumeId AND last_seen_scan_id != :currentScanSessionId
        """,
    )
    suspend fun deleteStale(volumeId: String, currentScanSessionId: String): Int

    @Query("DELETE FROM file_index WHERE volume_id = :volumeId")
    suspend fun clearVolume(volumeId: String)
}
