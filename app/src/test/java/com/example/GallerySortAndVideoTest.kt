package com.example

import com.example.data.local.DriveItemEntity
import com.example.ui.GalleryMediaFilter
import com.example.ui.GallerySortField
import com.example.ui.components.buildVideoStreamCandidates
import com.example.ui.filterAndSortGalleryMedia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GallerySortAndVideoTest {

    private val sampleMedia = listOf(
        DriveItemEntity(
            itemId = "p_b",
            rootFolderId = "sam",
            parentFolderId = "sam",
            name = "banana.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 500L,
            modifiedTimestamp = 2000L
        ),
        DriveItemEntity(
            itemId = "p_a",
            rootFolderId = "sam",
            parentFolderId = "sam",
            name = "Apple.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 2000L,
            modifiedTimestamp = 1000L
        ),
        DriveItemEntity(
            itemId = "v_c",
            rootFolderId = "hatho",
            parentFolderId = "hatho",
            name = "clip.mp4",
            mimeType = "video/mp4",
            sizeBytes = 9000L,
            modifiedTimestamp = 3000L
        ),
        DriveItemEntity(
            itemId = "p_null",
            rootFolderId = "hatho",
            parentFolderId = "hatho",
            name = "zebra.png",
            mimeType = "image/png",
            sizeBytes = null,
            modifiedTimestamp = 1500L
        )
    )

    @Test
    fun `filters by folder and media type`() {
        val videosOnly = filterAndSortGalleryMedia(
            media = sampleMedia,
            folderFilter = null,
            mediaFilter = GalleryMediaFilter.VIDEOS,
            sortField = GallerySortField.DATE_MODIFIED,
            ascending = false
        )
        assertEquals(listOf("v_c"), videosOnly.map { it.itemId })

        val samPhotos = filterAndSortGalleryMedia(
            media = sampleMedia,
            folderFilter = "sam",
            mediaFilter = GalleryMediaFilter.PHOTOS,
            sortField = GallerySortField.NAME,
            ascending = true
        )
        assertEquals(listOf("p_a", "p_b"), samPhotos.map { it.itemId })
    }

    @Test
    fun `sorts by date name and size in both directions`() {
        val newestFirst = filterAndSortGalleryMedia(
            sampleMedia, null, GalleryMediaFilter.ALL, GallerySortField.DATE_MODIFIED, ascending = false
        )
        assertEquals(listOf("v_c", "p_b", "p_null", "p_a"), newestFirst.map { it.itemId })

        val oldestFirst = filterAndSortGalleryMedia(
            sampleMedia, null, GalleryMediaFilter.ALL, GallerySortField.DATE_MODIFIED, ascending = true
        )
        assertEquals(listOf("p_a", "p_null", "p_b", "v_c"), oldestFirst.map { it.itemId })

        val nameAsc = filterAndSortGalleryMedia(
            sampleMedia, null, GalleryMediaFilter.ALL, GallerySortField.NAME, ascending = true
        )
        assertEquals(listOf("p_a", "p_b", "v_c", "p_null"), nameAsc.map { it.itemId })

        val sizeDesc = filterAndSortGalleryMedia(
            sampleMedia, null, GalleryMediaFilter.ALL, GallerySortField.SIZE, ascending = false
        )
        assertEquals(listOf("v_c", "p_a", "p_b", "p_null"), sizeDesc.map { it.itemId })
    }

    @Test
    fun `builds prioritized stream candidates for live and sample videos`() {
        val liveVideo = DriveItemEntity(
            itemId = "abc123",
            rootFolderId = "sam",
            parentFolderId = "sam",
            name = "trip.mp4",
            mimeType = "video/mp4",
            webContentLink = "https://drive.google.com/uc?export=download&id=abc123",
            localContentUri = "content://media/picker/1"
        )
        val urls = buildVideoStreamCandidates(liveVideo, activeApiKey = "test_key")
        assertEquals("content://media/picker/1", urls[0])
        assertEquals("https://drive.usercontent.google.com/download?id=abc123&export=download&confirm=t", urls[1])
        assertTrue(urls.any { it.contains("alt=media&key=test_key") })

        val sampleVideo = liveVideo.copy(isSample = true, localContentUri = null)
        assertTrue(buildVideoStreamCandidates(sampleVideo, activeApiKey = "test_key").isEmpty())
    }
}
