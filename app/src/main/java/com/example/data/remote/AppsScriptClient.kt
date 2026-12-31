package com.example.data.remote

import com.example.data.local.DriveItemEntity
import com.example.util.DRIVE_FOLDER_MIME
import com.example.util.DriveFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AppsScriptActionResult(
    val id: String? = null,
    val name: String? = null,
    val mimeType: String? = null,
    val sizeBytes: Long? = null,
    val modifiedTime: String? = null
)

class AppsScriptClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
) {
    suspend fun fetchTree(scriptUrl: String, rootFolderId: String): List<DriveItemEntity> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(scriptUrl)
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("Apps Script returned HTTP ${response.code}")
                }
                if (body.trimStart().startsWith("<")) {
                    throw IOException("Apps Script returned HTML instead of JSON. Check: Services → Drive API is added, Run → doGet succeeds, deployment access is 'Anyone', and URL ends in /exec.")
                }
                parseTreeJson(body, rootFolderId)
            }
        }

    suspend fun postAction(scriptUrl: String, payload: JSONObject): AppsScriptActionResult =
        withContext(Dispatchers.IO) {
            val requestBody = payload.toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder()
                .url(scriptUrl)
                .post(requestBody)
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("Apps Script returned HTTP ${response.code}")
                }
                if (body.trimStart().startsWith("<")) {
                    throw IOException("Update your Apps Script Code.gs to add doPost(e) for write actions, then deploy a New Version.")
                }
                val json = JSONObject(body)
                if (json.has("ok") && !json.optBoolean("ok", true)) {
                    throw IOException(json.optString("error", "Apps Script action failed."))
                }
                AppsScriptActionResult(
                    id = json.optString("id").takeIf { it.isNotBlank() },
                    name = json.optString("name").takeIf { it.isNotBlank() },
                    mimeType = json.optString("mimeType").takeIf { it.isNotBlank() },
                    sizeBytes = json.optLong("size", -1L).takeIf { it >= 0L },
                    modifiedTime = json.optString("modifiedTime").takeIf { it.isNotBlank() }
                )
            }
        }

    companion object {
        fun parseTreeJson(jsonString: String, rootFolderId: String): List<DriveItemEntity> {
            val trimmed = jsonString.trim()
            val out = mutableListOf<DriveItemEntity>()
            val seenIds = mutableSetOf<String>()

            if (trimmed.startsWith("[")) {
                parseFlatFilesArray(JSONArray(trimmed), rootFolderId, rootFolderId, out, seenIds)
                return out
            }

            val rootJson = JSONObject(trimmed)
            if (rootJson.has("error") && !rootJson.optString("error").isNullOrBlank()) {
                throw IOException(rootJson.optString("error"))
            }

            // Standard { files: [...] } payload
            val flatFiles = rootJson.optJSONArray("files")
            if (flatFiles != null && !rootJson.has("folders") && !rootJson.has("photos")) {
                parseFlatFilesArray(flatFiles, rootFolderId, rootFolderId, out, seenIds)
                return out
            }

            // Matches user's Apps Script Code.gs recursive tree: { folders: [...], photos: [...], files: [...] }
            walkNode(rootJson, rootFolderId, rootFolderId, out, seenIds)
            return out
        }

        private fun walkNode(
            node: JSONObject,
            rootFolderId: String,
            parentFolderId: String,
            out: MutableList<DriveItemEntity>,
            seenIds: MutableSet<String>
        ) {
            val folders = node.optJSONArray("folders")
            if (folders != null) {
                for (i in 0 until folders.length()) {
                    val f = folders.optJSONObject(i) ?: continue
                    val id = f.optString("id").takeIf { it.isNotBlank() }
                        ?: "${parentFolderId}_sub_${f.optString("name", "Folder_$i")}_$i"
                    val name = f.optString("name", "Untitled Folder")
                    val modified = f.optString("date").takeIf { it.isNotBlank() }
                        ?: f.optString("modifiedTime").takeIf { it.isNotBlank() }

                    if (seenIds.add(id)) {
                        out.add(
                            DriveItemEntity(
                                itemId = id,
                                rootFolderId = rootFolderId,
                                parentFolderId = parentFolderId,
                                name = name,
                                mimeType = DRIVE_FOLDER_MIME,
                                modifiedTime = modified,
                                modifiedTimestamp = DriveFormatters.parseIsoTimestamp(modified) ?: 0L,
                                webViewLink = "https://drive.google.com/drive/folders/$id",
                                canEdit = true,
                                canRename = true,
                                canDelete = true,
                                canAddChildren = true,
                                isSample = false
                            )
                        )
                    }

                    // Support nested tree directly on the folder object OR under "children"
                    val childContainer = f.optJSONObject("children") ?: f
                    walkNode(childContainer, rootFolderId, id, out, seenIds)
                }
            }

            val photos = node.optJSONArray("photos")
            if (photos != null) {
                parseMediaOrFileArray(photos, rootFolderId, parentFolderId, defaultMime = "image/jpeg", out, seenIds)
            }

            val files = node.optJSONArray("files")
            if (files != null) {
                parseMediaOrFileArray(files, rootFolderId, parentFolderId, defaultMime = "application/octet-stream", out, seenIds)
            }
        }

        private fun parseFlatFilesArray(
            array: JSONArray,
            rootFolderId: String,
            parentFolderId: String,
            out: MutableList<DriveItemEntity>,
            seenIds: MutableSet<String>
        ) {
            parseMediaOrFileArray(array, rootFolderId, parentFolderId, defaultMime = "application/octet-stream", out, seenIds)
        }

        private fun parseMediaOrFileArray(
            array: JSONArray,
            rootFolderId: String,
            parentFolderId: String,
            defaultMime: String,
            out: MutableList<DriveItemEntity>,
            seenIds: MutableSet<String>
        ) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                if (!seenIds.add(id)) continue

                val name = obj.optString("name", "Untitled")
                val rawMime = obj.optString("mimeType").takeIf { it.isNotBlank() }
                val mimeType = rawMime ?: inferMimeFromName(name, defaultMime)
                val dateStr = obj.optString("date").takeIf { it.isNotBlank() }
                    ?: obj.optString("modifiedTime").takeIf { it.isNotBlank() }
                    ?: obj.optString("createdTime").takeIf { it.isNotBlank() }
                val sizeVal = obj.optString("size").toLongOrNull()
                    ?: obj.optLong("size", -1L).takeIf { it >= 0L }

                val thumb = obj.optString("thumbnailLink").takeIf { it.isNotBlank() }
                    ?: if (DriveFormatters.isMedia(mimeType)) {
                        "https://drive.google.com/thumbnail?id=$id&sz=w800"
                    } else null

                val viewUrl = obj.optString("webViewLink").takeIf { it.isNotBlank() }
                    ?: if (mimeType == DRIVE_FOLDER_MIME) {
                        "https://drive.google.com/drive/folders/$id"
                    } else {
                        "https://drive.google.com/file/d/$id/view"
                    }

                val downloadUrl = obj.optString("webContentLink").takeIf { it.isNotBlank() }
                    ?: if (mimeType != DRIVE_FOLDER_MIME) {
                        "https://drive.google.com/uc?export=download&id=$id"
                    } else null

                out.add(
                    DriveItemEntity(
                        itemId = id,
                        rootFolderId = rootFolderId,
                        parentFolderId = parentFolderId,
                        name = name,
                        mimeType = mimeType,
                        sizeBytes = sizeVal,
                        modifiedTime = dateStr,
                        modifiedTimestamp = DriveFormatters.parseIsoTimestamp(dateStr) ?: 0L,
                        thumbnailLink = thumb,
                        webViewLink = viewUrl,
                        webContentLink = downloadUrl,
                        canEdit = true,
                        canRename = true,
                        canDelete = true,
                        canAddChildren = mimeType == DRIVE_FOLDER_MIME,
                        isSample = false
                    )
                )
            }
        }

        private fun inferMimeFromName(name: String, fallback: String): String {
            return when (name.substringAfterLast('.', "").lowercase(Locale.US)) {
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                "heic" -> "image/heic"
                "mp4", "m4v" -> "video/mp4"
                "mov" -> "video/quicktime"
                "mkv" -> "video/x-matroska"
                "webm" -> "video/webm"
                "pdf" -> "application/pdf"
                "doc" -> "application/msword"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                "xls" -> "application/vnd.ms-excel"
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                "csv" -> "text/csv"
                "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                "txt" -> "text/plain"
                "md" -> "text/markdown"
                "zip" -> "application/zip"
                "rar" -> "application/x-rar-compressed"
                "7z" -> "application/x-7z-compressed"
                "apk" -> "application/vnd.android.package-archive"
                "mp3" -> "audio/mpeg"
                "m4a" -> "audio/mp4"
                "wav" -> "audio/wav"
                "flac" -> "audio/flac"
                else -> fallback
            }
        }
    }
}
