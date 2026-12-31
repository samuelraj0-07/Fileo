package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object FolderSyncStatus {
    const val OK = "OK"
    const val PREVIEW = "PREVIEW"
    const val ERROR_403 = "ERROR_403"
    const val ERROR_404 = "ERROR_404"
    const val ERROR_401 = "ERROR_401"
    const val ERROR_GENERIC = "ERROR_GENERIC"
    const val SYNCING = "SYNCING"
}

object FolderAccessMode {
    const val READ_ONLY = "READ_ONLY"
    const val EDITOR_LINK = "EDITOR_LINK"
    const val SHARED_DRIVE = "SHARED_DRIVE"
    const val APPS_SCRIPT = "APPS_SCRIPT"
}

@Entity(tableName = "linked_folders")
data class FolderEntity(
    @PrimaryKey val folderId: String,
    val customName: String,
    val sourceUrl: String,
    val driveLabel: String = "My Drive",
    val accessMode: String = FolderAccessMode.EDITOR_LINK,
    val driveId: String? = null,
    val oauthTokenOverride: String? = null,
    val appsScriptUrl: String? = null,
    val isSample: Boolean = false,
    val syncStatus: String = FolderSyncStatus.OK,
    val errorMessage: String? = null,
    val itemCount: Int = 0,
    val totalSizeBytes: Long = 0L,
    val lastSyncedAt: Long = 0L,
    val nextPageToken: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "drive_items",
    primaryKeys = ["rootFolderId", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["folderId"],
            childColumns = ["rootFolderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("rootFolderId"),
        Index("parentFolderId"),
        Index("mimeType")
    ]
)
data class DriveItemEntity(
    val itemId: String,
    val rootFolderId: String,
    val parentFolderId: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long? = null,
    val modifiedTime: String? = null,
    val modifiedTimestamp: Long = 0L,
    val thumbnailLink: String? = null,
    val webViewLink: String? = null,
    val webContentLink: String? = null,
    val iconLink: String? = null,
    val localDrawableName: String? = null,
    val localContentUri: String? = null,
    val videoDurationLabel: String? = null,
    val driveId: String? = null,
    val canEdit: Boolean = false,
    val canRename: Boolean = false,
    val canDelete: Boolean = false,
    val canAddChildren: Boolean = false,
    val isSample: Boolean = false
)
