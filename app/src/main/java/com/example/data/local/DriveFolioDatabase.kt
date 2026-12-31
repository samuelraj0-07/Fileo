package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [FolderEntity::class, DriveItemEntity::class],
    version = 3,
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

        fun getInstance(context: Context): DriveFolioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DriveFolioDatabase::class.java,
                    "drivefolio.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
