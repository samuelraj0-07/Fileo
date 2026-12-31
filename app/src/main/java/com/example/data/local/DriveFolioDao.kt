package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DriveFolioDao {
    @Query("SELECT * FROM linked_folders ORDER BY createdAt ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM linked_folders")
    suspend fun getAllFoldersOnce(): List<FolderEntity>

    @Query("SELECT * FROM linked_folders WHERE folderId = :folderId LIMIT 1")
    suspend fun getFolderById(folderId: String): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: FolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolders(folders: List<FolderEntity>)

    @Query(
        """
        UPDATE linked_folders
        SET customName = :newName,
            driveLabel = :driveLabel,
            accessMode = :accessMode,
            oauthTokenOverride = :oauthTokenOverride,
            appsScriptUrl = :appsScriptUrl
        WHERE folderId = :folderId
        """
    )
    suspend fun updateFolderSettings(
        folderId: String,
        newName: String,
        driveLabel: String,
        accessMode: String,
        oauthTokenOverride: String?,
        appsScriptUrl: String?
    )

    @Query("UPDATE linked_folders SET itemCount = :itemCount, totalSizeBytes = :totalSizeBytes WHERE folderId = :folderId")
    suspend fun updateFolderStats(folderId: String, itemCount: Int, totalSizeBytes: Long)

    @Query("DELETE FROM linked_folders WHERE folderId = :folderId")
    suspend fun deleteFolderById(folderId: String)

    @Query("DELETE FROM linked_folders WHERE isSample = 1")
    suspend fun deleteAllSampleFolders()

    @Query(
        """
        SELECT * FROM drive_items
        WHERE rootFolderId = :rootFolderId AND parentFolderId = :parentFolderId
        ORDER BY CASE WHEN mimeType = 'application/vnd.google-apps.folder' THEN 0 ELSE 1 END,
                 name COLLATE NOCASE ASC
        """
    )
    fun observeItemsInFolder(
        rootFolderId: String,
        parentFolderId: String
    ): Flow<List<DriveItemEntity>>

    @Query(
        """
        SELECT * FROM drive_items
        WHERE mimeType LIKE 'image/%' OR mimeType LIKE 'video/%'
        ORDER BY modifiedTimestamp DESC, name COLLATE NOCASE ASC
        """
    )
    fun observeAllMedia(): Flow<List<DriveItemEntity>>

    @Query(
        """
        SELECT * FROM drive_items
        WHERE mimeType != 'application/vnd.google-apps.folder'
          AND mimeType NOT LIKE 'image/%'
          AND mimeType NOT LIKE 'video/%'
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observeAllNonMediaFiles(): Flow<List<DriveItemEntity>>

    @Query("SELECT * FROM drive_items")
    fun observeAllItems(): Flow<List<DriveItemEntity>>

    @Query("SELECT * FROM drive_items WHERE itemId = :itemId LIMIT 1")
    suspend fun getItemById(itemId: String): DriveItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: DriveItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<DriveItemEntity>)

    @Query("UPDATE drive_items SET name = :newName, modifiedTime = :modifiedTime, modifiedTimestamp = :modifiedTimestamp WHERE itemId = :itemId")
    suspend fun renameItem(itemId: String, newName: String, modifiedTime: String, modifiedTimestamp: Long)

    @Query("DELETE FROM drive_items WHERE itemId = :itemId OR parentFolderId = :itemId")
    suspend fun deleteItemAndDirectChildren(itemId: String)

    @Query("DELETE FROM drive_items WHERE rootFolderId = :rootFolderId AND parentFolderId = :parentFolderId")
    suspend fun clearItemsInParent(rootFolderId: String, parentFolderId: String)

    @Query("DELETE FROM drive_items WHERE rootFolderId = :rootFolderId")
    suspend fun clearAllItemsInRoot(rootFolderId: String)

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM drive_items WHERE rootFolderId = :rootFolderId")
    suspend fun sumSizeInRoot(rootFolderId: String): Long

    @Query("SELECT COUNT(*) FROM drive_items WHERE rootFolderId = :rootFolderId")
    suspend fun countAllItemsInRoot(rootFolderId: String): Int

    @Transaction
    suspend fun replaceParentItems(
        rootFolderId: String,
        parentFolderId: String,
        items: List<DriveItemEntity>
    ) {
        clearItemsInParent(rootFolderId, parentFolderId)
        if (items.isNotEmpty()) {
            upsertItems(items)
        }
    }

    @Transaction
    suspend fun replaceAllItemsInRoot(
        rootFolderId: String,
        items: List<DriveItemEntity>
    ) {
        clearAllItemsInRoot(rootFolderId)
        if (items.isNotEmpty()) {
            upsertItems(items)
        }
    }
}
