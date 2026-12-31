package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DriveFolioDao
import com.example.data.local.DriveFolioDatabase
import com.example.data.local.DriveItemEntity
import com.example.data.local.FolderAccessMode
import com.example.data.local.FolderEntity
import com.example.data.local.FolderSyncStatus
import com.example.util.DRIVE_FOLDER_MIME
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DriveFolioDaoTest {

    private lateinit var database: DriveFolioDatabase
    private lateinit var dao: DriveFolioDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DriveFolioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.dao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `upsertFolder updates metadata without cascade deleting child items`() = runBlocking {
        val rootFolder = FolderEntity(
            folderId = "root_sam",
            customName = "sam",
            sourceUrl = "https://drive.google.com/drive/folders/root_sam",
            driveLabel = "My Drive",
            accessMode = FolderAccessMode.APPS_SCRIPT,
            appsScriptUrl = "https://script.google.com/macros/s/example/exec",
            syncStatus = FolderSyncStatus.SYNCING
        )
        dao.upsertFolder(rootFolder)

        val items = listOf(
            DriveItemEntity(
                itemId = "sub_1",
                rootFolderId = "root_sam",
                parentFolderId = "root_sam",
                name = "Albums",
                mimeType = DRIVE_FOLDER_MIME
            ),
            DriveItemEntity(
                itemId = "img_1",
                rootFolderId = "root_sam",
                parentFolderId = "root_sam",
                name = "photo.jpg",
                mimeType = "image/jpeg",
                sizeBytes = 2048L
            ),
            DriveItemEntity(
                itemId = "doc_1",
                rootFolderId = "root_sam",
                parentFolderId = "root_sam",
                name = "notes.pdf",
                mimeType = "application/pdf",
                sizeBytes = 4096L
            )
        )
        dao.replaceAllItemsInRoot("root_sam", items)

        // Updating the parent row after sync must NOT trigger ON DELETE CASCADE.
        dao.upsertFolder(
            rootFolder.copy(
                syncStatus = FolderSyncStatus.OK,
                itemCount = items.size,
                totalSizeBytes = 6144L,
                lastSyncedAt = 1_700_000_000_000L
            )
        )

        val folderItems = dao.observeItemsInFolder("root_sam", "root_sam").first()
        val mediaItems = dao.observeAllMedia().first()
        val nonMediaItems = dao.observeAllNonMediaFiles().first()

        assertEquals(3, folderItems.size)
        assertEquals(1, mediaItems.size)
        assertEquals("img_1", mediaItems.first().itemId)
        assertEquals(1, nonMediaItems.size)
        assertEquals("doc_1", nonMediaItems.first().itemId)
    }

    @Test
    fun `deleteFolderById still cascades deletion to child items`() = runBlocking {
        val rootFolder = FolderEntity(
            folderId = "root_delete",
            customName = "temp",
            sourceUrl = "https://drive.google.com/drive/folders/root_delete"
        )
        dao.upsertFolder(rootFolder)
        dao.upsertItem(
            DriveItemEntity(
                itemId = "child_1",
                rootFolderId = "root_delete",
                parentFolderId = "root_delete",
                name = "file.txt",
                mimeType = "text/plain",
                sizeBytes = 100L
            )
        )

        dao.deleteFolderById("root_delete")

        assertTrue(dao.observeItemsInFolder("root_delete", "root_delete").first().isEmpty())
    }

    @Test
    fun `same itemId in two linked folders stays isolated and never steals rows`() = runBlocking {
        val sam = FolderEntity(
            folderId = "gas_sam",
            customName = "sam",
            sourceUrl = "https://script.google.com/macros/s/sam/exec"
        )
        val hatho = FolderEntity(
            folderId = "gas_hatho",
            customName = "hatho",
            sourceUrl = "https://script.google.com/macros/s/hatho/exec"
        )
        dao.upsertFolders(listOf(sam, hatho))

        val samItem = DriveItemEntity(
            itemId = "shared_photo_1",
            rootFolderId = "gas_sam",
            parentFolderId = "gas_sam",
            name = "IMG_001.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 1024L
        )
        val hathoItem = samItem.copy(
            rootFolderId = "gas_hatho",
            parentFolderId = "gas_hatho"
        )

        dao.replaceAllItemsInRoot("gas_sam", listOf(samItem))
        dao.replaceAllItemsInRoot("gas_hatho", listOf(hathoItem))

        assertEquals(1, dao.observeItemsInFolder("gas_sam", "gas_sam").first().size)
        assertEquals(1, dao.observeItemsInFolder("gas_hatho", "gas_hatho").first().size)
        assertEquals(2, dao.observeAllMedia().first().size)

        // Deleting from hatho must leave sam's copy intact.
        dao.deleteItemAndDirectChildren("gas_hatho", "shared_photo_1")
        assertEquals(1, dao.observeItemsInFolder("gas_sam", "gas_sam").first().size)
        assertTrue(dao.observeItemsInFolder("gas_hatho", "gas_hatho").first().isEmpty())
    }
}
