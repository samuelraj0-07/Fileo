package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [FolderEntity::class, DriveItemEntity::class],
    version = 4,
    exportSchema = false
)
abstract class DriveFolioDatabase : RoomDatabase() {
    abstract fun dao(): DriveFolioDao

    companion object {
        @Volatile
        private var INSTANCE: DriveFolioDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE linked_folders ADD COLUMN driveLabel TEXT NOT NULL DEFAULT 'My Drive'")
                db.execSQL("ALTER TABLE linked_folders ADD COLUMN accessMode TEXT NOT NULL DEFAULT 'EDITOR_LINK'")
                db.execSQL("ALTER TABLE linked_folders ADD COLUMN driveId TEXT")
                db.execSQL("ALTER TABLE linked_folders ADD COLUMN oauthTokenOverride TEXT")

                db.execSQL("ALTER TABLE drive_items ADD COLUMN localContentUri TEXT")
                db.execSQL("ALTER TABLE drive_items ADD COLUMN driveId TEXT")
                db.execSQL("ALTER TABLE drive_items ADD COLUMN canEdit INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE drive_items ADD COLUMN canRename INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE drive_items ADD COLUMN canDelete INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE drive_items ADD COLUMN canAddChildren INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE linked_folders ADD COLUMN appsScriptUrl TEXT")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `drive_items_new` (
                        `itemId` TEXT NOT NULL,
                        `rootFolderId` TEXT NOT NULL,
                        `parentFolderId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `sizeBytes` INTEGER,
                        `modifiedTime` TEXT,
                        `modifiedTimestamp` INTEGER NOT NULL,
                        `thumbnailLink` TEXT,
                        `webViewLink` TEXT,
                        `webContentLink` TEXT,
                        `iconLink` TEXT,
                        `localDrawableName` TEXT,
                        `localContentUri` TEXT,
                        `videoDurationLabel` TEXT,
                        `driveId` TEXT,
                        `canEdit` INTEGER NOT NULL,
                        `canRename` INTEGER NOT NULL,
                        `canDelete` INTEGER NOT NULL,
                        `canAddChildren` INTEGER NOT NULL,
                        `isSample` INTEGER NOT NULL,
                        PRIMARY KEY(`rootFolderId`, `itemId`),
                        FOREIGN KEY(`rootFolderId`) REFERENCES `linked_folders`(`folderId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR REPLACE INTO `drive_items_new` (
                        `itemId`, `rootFolderId`, `parentFolderId`, `name`, `mimeType`,
                        `sizeBytes`, `modifiedTime`, `modifiedTimestamp`, `thumbnailLink`,
                        `webViewLink`, `webContentLink`, `iconLink`, `localDrawableName`,
                        `localContentUri`, `videoDurationLabel`, `driveId`, `canEdit`,
                        `canRename`, `canDelete`, `canAddChildren`, `isSample`
                    )
                    SELECT
                        `itemId`, `rootFolderId`, `parentFolderId`, `name`, `mimeType`,
                        `sizeBytes`, `modifiedTime`, `modifiedTimestamp`, `thumbnailLink`,
                        `webViewLink`, `webContentLink`, `iconLink`, `localDrawableName`,
                        `localContentUri`, `videoDurationLabel`, `driveId`, `canEdit`,
                        `canRename`, `canDelete`, `canAddChildren`, `isSample`
                    FROM `drive_items`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `drive_items`")
                db.execSQL("ALTER TABLE `drive_items_new` RENAME TO `drive_items`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_drive_items_rootFolderId` ON `drive_items` (`rootFolderId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_drive_items_parentFolderId` ON `drive_items` (`parentFolderId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_drive_items_mimeType` ON `drive_items` (`mimeType`)")
            }
        }

        fun getInstance(context: Context): DriveFolioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DriveFolioDatabase::class.java,
                    "drivefolio.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
