package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DriveFilesListResponse(
    val nextPageToken: String? = null,
    val files: List<DriveFileDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DriveCapabilitiesDto(
    val canEdit: Boolean? = null,
    val canAddChildren: Boolean? = null,
    val canDelete: Boolean? = null,
    val canRename: Boolean? = null,
    val canDownload: Boolean? = null,
    val canTrash: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class DriveFileDto(
    val id: String,
    val name: String,
    val mimeType: String,
    val size: String? = null,
    val modifiedTime: String? = null,
    val thumbnailLink: String? = null,
    val webViewLink: String? = null,
    val webContentLink: String? = null,
    val iconLink: String? = null,
    val driveId: String? = null,
    val capabilities: DriveCapabilitiesDto? = null
)

@JsonClass(generateAdapter = true)
data class CreateFolderRequest(
    val name: String,
    val mimeType: String = "application/vnd.google-apps.folder",
    val parents: List<String>
)

@JsonClass(generateAdapter = true)
data class UpdateFileRequest(
    val name: String? = null,
    val trashed: Boolean? = null
)
