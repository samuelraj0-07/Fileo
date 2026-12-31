package com.example.data

import com.example.data.local.DriveItemEntity
import com.example.data.local.FolderAccessMode
import com.example.data.local.FolderEntity
import com.example.data.local.FolderSyncStatus
import com.example.util.DRIVE_FOLDER_MIME
import com.example.util.DriveFormatters

object SamplePreviewData {
    private const val FOLDER_ALPS = "sample_alps_expedition_01"
    private const val FOLDER_STUDIO = "sample_studio_arch_02"
    private const val FOLDER_KYOTO = "sample_kyoto_notes_03"
    private const val SUB_ALPS_RAW = "sample_alps_sub_raw_01"
    private const val SUB_STUDIO_PLANS = "sample_studio_sub_plans_02"

    fun sampleFolders(): List<FolderEntity> {
        val now = System.currentTimeMillis()
        val items = sampleItems()
        return listOf(
            FolderEntity(
                folderId = FOLDER_ALPS,
                customName = "Alpine Expedition",
                sourceUrl = "https://drive.google.com/drive/folders/$FOLDER_ALPS",
                driveLabel = "Personal Drive",
                accessMode = FolderAccessMode.EDITOR_LINK,
                isSample = true,
                syncStatus = FolderSyncStatus.PREVIEW,
                itemCount = items.count { it.rootFolderId == FOLDER_ALPS },
                totalSizeBytes = items.filter { it.rootFolderId == FOLDER_ALPS }.sumOf { it.sizeBytes ?: 0L },
                lastSyncedAt = now - 600_000L,
                createdAt = now - 300_000L
            ),
            FolderEntity(
                folderId = FOLDER_STUDIO,
                customName = "Studio Architecture",
                sourceUrl = "https://drive.google.com/drive/folders/$FOLDER_STUDIO",
                driveLabel = "Studio Shared Drive",
                accessMode = FolderAccessMode.SHARED_DRIVE,
                driveId = "shared_drive_studio_01",
                isSample = true,
                syncStatus = FolderSyncStatus.PREVIEW,
                itemCount = items.count { it.rootFolderId == FOLDER_STUDIO },
                totalSizeBytes = items.filter { it.rootFolderId == FOLDER_STUDIO }.sumOf { it.sizeBytes ?: 0L },
                lastSyncedAt = now - 1_200_000L,
                createdAt = now - 200_000L
            ),
            FolderEntity(
                folderId = FOLDER_KYOTO,
                customName = "Kyoto Field Notes",
                sourceUrl = "https://drive.google.com/drive/folders/$FOLDER_KYOTO",
                driveLabel = "Client Drive",
                accessMode = FolderAccessMode.EDITOR_LINK,
                isSample = true,
                syncStatus = FolderSyncStatus.PREVIEW,
                itemCount = items.count { it.rootFolderId == FOLDER_KYOTO },
                totalSizeBytes = items.filter { it.rootFolderId == FOLDER_KYOTO }.sumOf { it.sizeBytes ?: 0L },
                lastSyncedAt = now - 2_400_000L,
                createdAt = now - 100_000L
            )
        )
    }

    fun sampleItems(): List<DriveItemEntity> = listOf(
        DriveItemEntity(
            itemId = SUB_ALPS_RAW,
            rootFolderId = FOLDER_ALPS,
            parentFolderId = FOLDER_ALPS,
            name = "Drone Selects",
            mimeType = DRIVE_FOLDER_MIME,
            modifiedTime = "2026-11-18T14:20:00Z",
            modifiedTimestamp = DriveFormatters.parseIsoTimestamp("2026-11-18T14:20:00Z") ?: 0L,
            canEdit = true,
            canRename = true,
            canDelete = true,
            canAddChildren = true,
            isSample = true
        ),
        item(
            id = "s_img_1",
            root = FOLDER_ALPS,
            parent = FOLDER_ALPS,
            name = "Dolomites_Sunrise_Mirror.jpg",
            mime = "image/jpeg",
            size = 4_820_400L,
            modified = "2026-11-18T06:42:15Z",
            drawable = "img_sample_alpine"
        ),
        item(
            id = "s_vid_1",
            root = FOLDER_ALPS,
            parent = FOLDER_ALPS,
            name = "Coastal_Cliffs_4K_Flyover.mp4",
            mime = "video/mp4",
            size = 84_500_000L,
            modified = "2026-11-16T17:10:00Z",
            drawable = "img_sample_coast",
            videoDuration = "01:42"
        ),
        item(
            id = "s_img_2",
            root = FOLDER_ALPS,
            parent = FOLDER_ALPS,
            name = "Limestone_Cove_Panorama.jpg",
            mime = "image/jpeg",
            size = 5_140_200L,
            modified = "2026-11-15T15:54:00Z",
            drawable = "img_sample_coast"
        ),
        item(
            id = "s_doc_1",
            root = FOLDER_ALPS,
            parent = FOLDER_ALPS,
            name = "Trail_Logistics_Checklist.pdf",
            mime = "application/pdf",
            size = 2_480_100L,
            modified = "2026-11-14T11:30:00Z"
        ),
        item(
            id = "s_doc_2",
            root = FOLDER_ALPS,
            parent = FOLDER_ALPS,
            name = "GPX_Waypoints_Pack.zip",
            mime = "application/zip",
            size = 18_920_000L,
            modified = "2026-11-12T09:15:00Z"
        ),
        item(
            id = "s_img_sub_1",
            root = FOLDER_ALPS,
            parent = SUB_ALPS_RAW,
            name = "Glacier_Ridge_GoldenHour.jpg",
            mime = "image/jpeg",
            size = 6_310_800L,
            modified = "2026-11-18T07:05:10Z",
            drawable = "img_sample_alpine"
        ),
        item(
            id = "s_vid_sub_1",
            root = FOLDER_ALPS,
            parent = SUB_ALPS_RAW,
            name = "Alpine_Valley_Timelapse.mp4",
            mime = "video/mp4",
            size = 52_300_000L,
            modified = "2026-11-17T18:22:00Z",
            drawable = "img_sample_alpine",
            videoDuration = "00:58"
        ),
        item(
            id = "s_doc_sub_1",
            root = FOLDER_ALPS,
            parent = SUB_ALPS_RAW,
            name = "Flight_Color_Grading_Notes.md",
            mime = "text/markdown",
            size = 18_420L,
            modified = "2026-11-18T14:20:00Z"
        ),

        DriveItemEntity(
            itemId = SUB_STUDIO_PLANS,
            rootFolderId = FOLDER_STUDIO,
            parentFolderId = FOLDER_STUDIO,
            name = "Elevations & Specs",
            mimeType = DRIVE_FOLDER_MIME,
            modifiedTime = "2026-11-10T10:00:00Z",
            modifiedTimestamp = DriveFormatters.parseIsoTimestamp("2026-11-10T10:00:00Z") ?: 0L,
            driveId = "shared_drive_studio_01",
            canEdit = true,
            canRename = true,
            canDelete = true,
            canAddChildren = true,
            isSample = true
        ),
        item(
            id = "s_img_3",
            root = FOLDER_STUDIO,
            parent = FOLDER_STUDIO,
            name = "North_Window_Oak_Desk.jpg",
            mime = "image/jpeg",
            size = 3_910_000L,
            modified = "2026-11-11T09:12:00Z",
            drawable = "img_sample_studio",
            driveId = "shared_drive_studio_01"
        ),
        item(
            id = "s_img_4",
            root = FOLDER_STUDIO,
            parent = FOLDER_STUDIO,
            name = "Linen_Daylight_Study.jpg",
            mime = "image/jpeg",
            size = 4_120_500L,
            modified = "2026-11-09T13:45:00Z",
            drawable = "img_sample_studio",
            driveId = "shared_drive_studio_01"
        ),
        item(
            id = "s_doc_3",
            root = FOLDER_STUDIO,
            parent = FOLDER_STUDIO,
            name = "Material_Palette_Schedule.xlsx",
            mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            size = 640_200L,
            modified = "2026-11-10T16:18:00Z",
            driveId = "shared_drive_studio_01"
        ),
        item(
            id = "s_doc_4",
            root = FOLDER_STUDIO,
            parent = FOLDER_STUDIO,
            name = "Client_Presentation_v3.pdf",
            mime = "application/pdf",
            size = 11_400_000L,
            modified = "2026-11-08T15:02:00Z",
            driveId = "shared_drive_studio_01"
        ),
        item(
            id = "s_doc_5",
            root = FOLDER_STUDIO,
            parent = FOLDER_STUDIO,
            name = "Site_Walkthrough_Companion.apk",
            mime = "application/vnd.android.package-archive",
            size = 24_700_000L,
            modified = "2026-11-07T19:40:00Z",
            driveId = "shared_drive_studio_01"
        ),
        item(
            id = "s_doc_sub_2",
            root = FOLDER_STUDIO,
            parent = SUB_STUDIO_PLANS,
            name = "Lighting_Fixture_Spec.docx",
            mime = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            size = 1_120_000L,
            modified = "2026-11-10T10:00:00Z",
            driveId = "shared_drive_studio_01"
        ),

        item(
            id = "s_img_5",
            root = FOLDER_KYOTO,
            parent = FOLDER_KYOTO,
            name = "Gion_Lanterns_After_Rain.jpg",
            mime = "image/jpeg",
            size = 5_460_000L,
            modified = "2026-11-05T20:15:00Z",
            drawable = "img_sample_lanterns"
        ),
        item(
            id = "s_vid_2",
            root = FOLDER_KYOTO,
            parent = FOLDER_KYOTO,
            name = "Evening_Alley_Rain_Walk.mp4",
            mime = "video/mp4",
            size = 61_800_000L,
            modified = "2026-11-05T20:32:00Z",
            drawable = "img_sample_lanterns",
            videoDuration = "02:14"
        ),
        item(
            id = "s_img_6",
            root = FOLDER_KYOTO,
            parent = FOLDER_KYOTO,
            name = "Aegean_Blue_Inspiration.jpg",
            mime = "image/jpeg",
            size = 3_780_000L,
            modified = "2026-11-03T16:40:00Z",
            drawable = "img_sample_coast"
        ),
        item(
            id = "s_aud_1",
            root = FOLDER_KYOTO,
            parent = FOLDER_KYOTO,
            name = "Kyoto_Temple_Ambient_Field.m4a",
            mime = "audio/mp4",
            size = 9_450_000L,
            modified = "2026-11-04T07:20:00Z"
        ),
        item(
            id = "s_doc_6",
            root = FOLDER_KYOTO,
            parent = FOLDER_KYOTO,
            name = "Architecture_Walk_Guide.docx",
            mime = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            size = 890_500L,
            modified = "2026-11-02T12:00:00Z"
        )
    )

    private fun item(
        id: String,
        root: String,
        parent: String,
        name: String,
        mime: String,
        size: Long,
        modified: String,
        drawable: String? = null,
        videoDuration: String? = null,
        driveId: String? = null
    ): DriveItemEntity = DriveItemEntity(
        itemId = id,
        rootFolderId = root,
        parentFolderId = parent,
        name = name,
        mimeType = mime,
        sizeBytes = size,
        modifiedTime = modified,
        modifiedTimestamp = DriveFormatters.parseIsoTimestamp(modified) ?: 0L,
        localDrawableName = drawable,
        videoDurationLabel = videoDuration,
        webViewLink = "https://drive.google.com/file/d/$id/view",
        webContentLink = null,
        driveId = driveId,
        canEdit = true,
        canRename = true,
        canDelete = true,
        canAddChildren = false,
        isSample = true
    )
}
