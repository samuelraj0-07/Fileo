package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.BuildConfig
import com.example.data.local.DriveFolioDao
import com.example.data.local.DriveItemEntity
import com.example.data.local.FolderAccessMode
import com.example.data.local.FolderEntity
import com.example.data.local.FolderSyncStatus
import com.example.data.local.SettingsDataStore
import com.example.data.remote.AppsScriptClient
import com.example.data.remote.CreateFolderRequest
import com.example.data.remote.DriveFileDto
import com.example.data.remote.GoogleDriveApiService
import com.example.data.remote.UpdateFileRequest
import com.example.util.DRIVE_FOLDER_MIME
import com.example.util.DriveFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class ApiKeySource {
    CUSTOM,
    BUILD_CONFIG,
    NONE
}

data class ApiKeyState(
    val activeKey: String,
    val source: ApiKeySource,
    val customKey: String,
    val hasBuildConfigKey: Boolean,
    val defaultOauthToken: String = ""
) {
    val isLiveMode: Boolean get() = activeKey.isNotBlank() || defaultOauthToken.isNotBlank()
    val hasDefaultWriteToken: Boolean get() = defaultOauthToken.isNotBlank()
}

class WriteAuthRequiredException(val folderWebUrl: String?) :
    IllegalStateException("OAuth 2.0 access token or Apps Script Web App required for Drive API writes.")

class DriveFolioRepository(
    private val dao: DriveFolioDao,
    private val settingsDataStore: SettingsDataStore,
    private val apiService: GoogleDriveApiService,
    private val appsScriptClient: AppsScriptClient = AppsScriptClient()
) {
    private val buildConfigKey: String
        get() {
            val raw = BuildConfig.DRIVE_API_KEY.trim()
            return if (raw.isBlank() || raw == "MY_DRIVE_API_KEY") "" else raw
        }

    val foldersFlow: Flow<List<FolderEntity>> = dao.observeFolders()
    val allItemsFlow: Flow<List<DriveItemEntity>> = dao.observeAllItems()
    val allMediaFlow: Flow<List<DriveItemEntity>> = dao.observeAllMedia()
    val allNonMediaFilesFlow: Flow<List<DriveItemEntity>> = dao.observeAllNonMediaFiles()

    val apiKeyStateFlow: Flow<ApiKeyState> = combine(
        settingsDataStore.customApiKeyFlow,
        settingsDataStore.defaultOauthTokenFlow
    ) { custom, oauth ->
        val buildKey = buildConfigKey
        when {
            custom.isNotBlank() -> ApiKeyState(
                activeKey = custom.trim(),
                source = ApiKeySource.CUSTOM,
                customKey = custom,
                hasBuildConfigKey = buildKey.isNotBlank(),
                defaultOauthToken = oauth
            )
            buildKey.isNotBlank() -> ApiKeyState(
                activeKey = buildKey,
                source = ApiKeySource.BUILD_CONFIG,
                customKey = "",
                hasBuildConfigKey = true,
                defaultOauthToken = oauth
            )
            else -> ApiKeyState(
                activeKey = "",
                source = ApiKeySource.NONE,
                customKey = "",
                hasBuildConfigKey = false,
                defaultOauthToken = oauth
            )
        }
    }

    val folderThumbnailsMapFlow: Flow<Map<String, List<DriveItemEntity>>> =
        combine(allMediaFlow, foldersFlow) { media, folders ->
            val grouped = media.groupBy { it.rootFolderId }
            folders.associate { folder ->
                folder.folderId to grouped[folder.folderId].orEmpty().take(3)
            }
        }

    fun observeItemsInFolder(rootFolderId: String, parentFolderId: String): Flow<List<DriveItemEntity>> =
        dao.observeItemsInFolder(rootFolderId, parentFolderId)

    suspend fun ensureSeededIfNeeded() {
        val alreadySeeded = settingsDataStore.hasSeededSamples()
        val existingFolders = dao.getAllFoldersOnce()
        if (!alreadySeeded && existingFolders.isEmpty() &&
            resolveActiveApiKey().isBlank() &&
            settingsDataStore.getDefaultOauthToken().isBlank()
        ) {
            restoreSampleFolders()
        }
    }

    suspend fun restoreSampleFolders() {
        dao.upsertFolders(SamplePreviewData.sampleFolders())
        dao.upsertItems(SamplePreviewData.sampleItems())
        settingsDataStore.markSamplesSeeded(true)
    }

    suspend fun removeSampleFolders() {
        dao.deleteAllSampleFolders()
        settingsDataStore.markSamplesSeeded(true)
    }

    suspend fun saveCustomApiKey(apiKey: String) {
        settingsDataStore.saveCustomApiKey(apiKey)
    }

    suspend fun saveDefaultOauthToken(token: String) {
        settingsDataStore.saveDefaultOauthToken(token)
    }

    suspend fun addFolderLink(
        folderId: String,
        normalizedUrl: String,
        customName: String,
        driveLabel: String,
        accessMode: String,
        oauthTokenOverride: String?,
        appsScriptUrl: String?
    ): Result<Unit> {
        val existing = dao.getFolderById(folderId)
        if (existing != null) {
            return Result.failure(IllegalStateException("DUPLICATE"))
        }

        val cleanScriptUrl = appsScriptUrl?.trim()?.takeIf { it.isNotBlank() }
        val cleanToken = oauthTokenOverride?.trim()?.removePrefix("Bearer ")?.trim()?.takeIf { it.isNotBlank() }
        val activeToken = cleanToken ?: settingsDataStore.getDefaultOauthToken()
        val activeKey = resolveActiveApiKey()
        val hasCreds = cleanScriptUrl != null || activeToken.isNotBlank() || activeKey.isNotBlank()

        val effectiveMode = if (cleanScriptUrl != null) FolderAccessMode.APPS_SCRIPT else accessMode
        val initialStatus = if (!hasCreds) FolderSyncStatus.PREVIEW else FolderSyncStatus.SYNCING

        val folder = FolderEntity(
            folderId = folderId,
            customName = customName.trim(),
            sourceUrl = normalizedUrl,
            driveLabel = driveLabel.trim().ifEmpty { if (cleanScriptUrl != null) "Apps Script" else "Shared Drive" },
            accessMode = effectiveMode,
            oauthTokenOverride = cleanToken,
            appsScriptUrl = cleanScriptUrl,
            isSample = false,
            syncStatus = initialStatus,
            errorMessage = if (!hasCreds) {
                "Add a Drive API key (read), OAuth token (read/write), or an Apps Script Web App URL."
            } else null,
            createdAt = System.currentTimeMillis()
        )
        dao.upsertFolder(folder)

        if (hasCreds) {
            syncFolderContents(rootFolderId = folderId, parentFolderId = folderId, loadNextPage = false)
        }
        return Result.success(Unit)
    }

    suspend fun updateFolderSettings(
        folderId: String,
        newName: String,
        driveLabel: String,
        accessMode: String,
        oauthTokenOverride: String?,
        appsScriptUrl: String?
    ) {
        val cleanScriptUrl = appsScriptUrl?.trim()?.takeIf { it.isNotBlank() }
        val cleanToken = oauthTokenOverride?.trim()?.removePrefix("Bearer ")?.trim()?.takeIf { it.isNotBlank() }
        val effectiveMode = if (cleanScriptUrl != null) FolderAccessMode.APPS_SCRIPT else accessMode
        dao.updateFolderSettings(
            folderId = folderId,
            newName = newName.trim(),
            driveLabel = driveLabel.trim().ifEmpty { "Shared Drive" },
            accessMode = effectiveMode,
            oauthTokenOverride = cleanToken,
            appsScriptUrl = cleanScriptUrl
        )
    }

    suspend fun deleteFolder(folderId: String) {
        dao.deleteFolderById(folderId)
    }

    suspend fun refreshAllFolders() {
        val folders = dao.getAllFoldersOnce()
        val defaultToken = settingsDataStore.getDefaultOauthToken()
        val activeKey = resolveActiveApiKey()
        for (folder in folders) {
            if (folder.isSample) continue
            val hasCreds = !folder.appsScriptUrl.isNullOrBlank() ||
                !folder.oauthTokenOverride.isNullOrBlank() ||
                defaultToken.isNotBlank() ||
                activeKey.isNotBlank()
            if (!hasCreds) {
                dao.upsertFolder(
                    folder.copy(
                        syncStatus = FolderSyncStatus.PREVIEW,
                        errorMessage = "Configure an Apps Script URL, API key, or OAuth token to sync."
                    )
                )
            } else {
                syncFolderContents(folder.folderId, folder.folderId, loadNextPage = false)
            }
        }
    }

    suspend fun syncFolderContents(
        rootFolderId: String,
        parentFolderId: String,
        loadNextPage: Boolean
    ): Result<String?> {
        val rootFolder = dao.getFolderById(rootFolderId) ?: return Result.success(null)
        if (rootFolder.isSample) {
            return Result.success(null)
        }

        // Priority 1: Google Apps Script Web App (bypasses API keys & expiring tokens!)
        val scriptUrl = rootFolder.appsScriptUrl?.trim().orEmpty()
        if (scriptUrl.isNotBlank()) {
            return try {
                val items = appsScriptClient.fetchTree(scriptUrl, rootFolderId)
                dao.replaceAllItemsInRoot(rootFolderId, items)
                val totalSize = items.sumOf { it.sizeBytes ?: 0L }
                dao.upsertFolder(
                    rootFolder.copy(
                        accessMode = FolderAccessMode.APPS_SCRIPT,
                        syncStatus = FolderSyncStatus.OK,
                        errorMessage = null,
                        itemCount = items.size,
                        totalSizeBytes = totalSize,
                        lastSyncedAt = System.currentTimeMillis(),
                        nextPageToken = null
                    )
                )
                Result.success(null)
            } catch (ex: Exception) {
                dao.upsertFolder(
                    rootFolder.copy(
                        syncStatus = FolderSyncStatus.ERROR_GENERIC,
                        errorMessage = ex.message ?: "Could not load Apps Script JSON."
                    )
                )
                Result.failure(ex)
            }
        }

        // Priority 2: Google Drive API v3 (OAuth Bearer token or public API Key)
        val token = resolveEffectiveOauthToken(rootFolder)
        val apiKey = resolveActiveApiKey()
        if (token.isBlank() && apiKey.isBlank()) {
            dao.upsertFolder(
                rootFolder.copy(
                    syncStatus = FolderSyncStatus.PREVIEW,
                    errorMessage = "Configure an Apps Script URL, Drive API key, or OAuth token to load live contents."
                )
            )
            return Result.success(null)
        }

        return try {
            val pageToken = if (loadNextPage) rootFolder.nextPageToken else null
            val query = "'$parentFolderId' in parents and trashed=false"
            val authHeader = token.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val keyParam = if (authHeader == null) apiKey else null

            val response = apiService.listFiles(
                authHeader = authHeader,
                query = query,
                pageToken = pageToken,
                apiKey = keyParam
            )

            val defaultWritable = authHeader != null && rootFolder.accessMode != FolderAccessMode.READ_ONLY
            val mapped = response.files.map { dto ->
                dto.toEntity(rootFolderId, parentFolderId, defaultWritable)
            }

            if (loadNextPage) {
                dao.upsertItems(mapped)
            } else {
                dao.replaceParentItems(rootFolderId, parentFolderId, mapped)
            }

            val detectedDriveId = response.files.firstOrNull { !it.driveId.isNullOrBlank() }?.driveId ?: rootFolder.driveId
            val totalItems = dao.countAllItemsInRoot(rootFolderId)
            val totalSize = dao.sumSizeInRoot(rootFolderId)
            dao.upsertFolder(
                rootFolder.copy(
                    driveId = detectedDriveId,
                    syncStatus = FolderSyncStatus.OK,
                    errorMessage = null,
                    itemCount = totalItems,
                    totalSizeBytes = totalSize,
                    lastSyncedAt = System.currentTimeMillis(),
                    nextPageToken = if (parentFolderId == rootFolderId) response.nextPageToken else rootFolder.nextPageToken
                )
            )
            Result.success(response.nextPageToken)
        } catch (http: HttpException) {
            val status = when (http.code()) {
                401 -> FolderSyncStatus.ERROR_401
                403 -> FolderSyncStatus.ERROR_403
                404 -> FolderSyncStatus.ERROR_404
                else -> FolderSyncStatus.ERROR_GENERIC
            }
            val friendlyMsg = when (http.code()) {
                401 -> "OAuth token expired or invalid (HTTP 401). Update your Bearer token or use an Apps Script URL."
                403 -> "Access denied (HTTP 403). Make sure the folder is shared publicly or connect via Apps Script."
                404 -> "Folder not found (HTTP 404). Verify the link and Shared Drive access."
                else -> "Google Drive returned HTTP ${http.code()}."
            }
            dao.upsertFolder(rootFolder.copy(syncStatus = status, errorMessage = friendlyMsg))
            Result.failure(http)
        } catch (io: IOException) {
            dao.upsertFolder(
                rootFolder.copy(
                    syncStatus = FolderSyncStatus.ERROR_GENERIC,
                    errorMessage = "Network unavailable. Showing cached items."
                )
            )
            Result.failure(io)
        }
    }

    suspend fun createSubfolder(
        rootFolderId: String,
        parentFolderId: String,
        folderName: String
    ): Result<Unit> {
        val cleanName = folderName.trim()
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Folder name is required."))
        val rootFolder = dao.getFolderById(rootFolderId) ?: return Result.failure(IllegalStateException("Folder not found."))

        if (rootFolder.isSample) {
            val newItem = DriveItemEntity(
                itemId = "sample_sub_${UUID.randomUUID().toString().take(8)}",
                rootFolderId = rootFolderId,
                parentFolderId = parentFolderId,
                name = cleanName,
                mimeType = DRIVE_FOLDER_MIME,
                modifiedTime = currentIsoUtc(),
                modifiedTimestamp = System.currentTimeMillis(),
                driveId = rootFolder.driveId,
                canEdit = true,
                canRename = true,
                canDelete = true,
                canAddChildren = true,
                isSample = true
            )
            dao.upsertItem(newItem)
            recalcFolderStats(rootFolderId)
            return Result.success(Unit)
        }

        // Apps Script write path
        val scriptUrl = rootFolder.appsScriptUrl?.trim().orEmpty()
        if (scriptUrl.isNotBlank()) {
            return runCatching {
                val payload = JSONObject().apply {
                    put("action", "createFolder")
                    if (parentFolderId != rootFolderId) put("parentId", parentFolderId)
                    put("name", cleanName)
                }
                val res = appsScriptClient.postAction(scriptUrl, payload)
                val newId = res.id ?: "gas_sub_${UUID.randomUUID().toString().take(8)}"
                dao.upsertItem(
                    DriveItemEntity(
                        itemId = newId,
                        rootFolderId = rootFolderId,
                        parentFolderId = parentFolderId,
                        name = res.name ?: cleanName,
                        mimeType = DRIVE_FOLDER_MIME,
                        modifiedTime = res.modifiedTime ?: currentIsoUtc(),
                        modifiedTimestamp = System.currentTimeMillis(),
                        webViewLink = "https://drive.google.com/drive/folders/$newId",
                        canEdit = true,
                        canRename = true,
                        canDelete = true,
                        canAddChildren = true,
                        isSample = false
                    )
                )
                recalcFolderStats(rootFolderId)
            }
        }

        val token = resolveEffectiveOauthToken(rootFolder)
        if (token.isBlank()) {
            return Result.failure(WriteAuthRequiredException(rootFolder.sourceUrl))
        }

        return runCatching {
            val created = apiService.createFolder(
                authHeader = "Bearer $token",
                body = CreateFolderRequest(
                    name = cleanName,
                    parents = listOf(parentFolderId)
                )
            )
            dao.upsertItem(created.toEntity(rootFolderId, parentFolderId, defaultWritable = true))
            recalcFolderStats(rootFolderId)
        }
    }

    suspend fun uploadUriToFolder(
        context: Context,
        rootFolderId: String,
        parentFolderId: String,
        uri: Uri
    ): Result<DriveItemEntity> = withContext(Dispatchers.IO) {
        val rootFolder = dao.getFolderById(rootFolderId)
            ?: return@withContext Result.failure(IllegalStateException("Folder not found."))

        val resolver = context.contentResolver
        var displayName = "uploaded_${System.currentTimeMillis()}"
        var sizeBytes: Long? = null
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
            }
        }
        val mimeType = resolver.getType(uri) ?: "application/octet-stream"

        runCatching {
            resolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        if (rootFolder.isSample) {
            val localItem = DriveItemEntity(
                itemId = "sample_up_${UUID.randomUUID().toString().take(8)}",
                rootFolderId = rootFolderId,
                parentFolderId = parentFolderId,
                name = displayName,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                modifiedTime = currentIsoUtc(),
                modifiedTimestamp = System.currentTimeMillis(),
                localContentUri = uri.toString(),
                driveId = rootFolder.driveId,
                canEdit = true,
                canRename = true,
                canDelete = true,
                canAddChildren = false,
                isSample = true
            )
            dao.upsertItem(localItem)
            recalcFolderStats(rootFolderId)
            return@withContext Result.success(localItem)
        }

        // Apps Script upload path (base64 JSON POST)
        val scriptUrl = rootFolder.appsScriptUrl?.trim().orEmpty()
        if (scriptUrl.isNotBlank()) {
            return@withContext runCatching {
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IOException("Could not read selected file.")
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val payload = JSONObject().apply {
                    put("action", "uploadFile")
                    if (parentFolderId != rootFolderId) put("parentId", parentFolderId)
                    put("name", displayName)
                    put("mimeType", mimeType)
                    put("base64", b64)
                }
                val res = appsScriptClient.postAction(scriptUrl, payload)
                val id = res.id ?: throw IOException("Apps Script upload did not return a file ID.")
                val entity = DriveItemEntity(
                    itemId = id,
                    rootFolderId = rootFolderId,
                    parentFolderId = parentFolderId,
                    name = res.name ?: displayName,
                    mimeType = res.mimeType ?: mimeType,
                    sizeBytes = res.sizeBytes ?: bytes.size.toLong(),
                    modifiedTime = res.modifiedTime ?: currentIsoUtc(),
                    modifiedTimestamp = System.currentTimeMillis(),
                    thumbnailLink = if (DriveFormatters.isMedia(mimeType)) {
                        "https://drive.google.com/thumbnail?id=$id&sz=w800"
                    } else null,
                    webViewLink = "https://drive.google.com/file/d/$id/view",
                    webContentLink = "https://drive.google.com/uc?export=download&id=$id",
                    localContentUri = uri.toString(),
                    canEdit = true,
                    canRename = true,
                    canDelete = true,
                    isSample = false
                )
                dao.upsertItem(entity)
                recalcFolderStats(rootFolderId)
                entity
            }
        }

        val token = resolveEffectiveOauthToken(rootFolder)
        if (token.isBlank()) {
            return@withContext Result.failure(WriteAuthRequiredException(rootFolder.sourceUrl))
        }

        runCatching {
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IOException("Could not read selected file.")

            val metadataJson = JSONObject().apply {
                put("name", displayName)
                put("parents", JSONArray().put(parentFolderId))
            }.toString()

            val metadataPart = metadataJson.toRequestBody("application/json; charset=utf-8".toMediaType())
            val mediaPart = MultipartBody.Part.createFormData(
                "file",
                displayName,
                bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            )

            val uploaded = apiService.uploadFileMultipart(
                authHeader = "Bearer $token",
                metadata = metadataPart,
                file = mediaPart
            )
            val entity = uploaded.toEntity(rootFolderId, parentFolderId, defaultWritable = true)
            dao.upsertItem(entity)
            recalcFolderStats(rootFolderId)
            entity
        }
    }

    suspend fun renameDriveItem(item: DriveItemEntity, newName: String): Result<Unit> {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty."))
        val rootFolder = dao.getFolderById(item.rootFolderId)
            ?: return Result.failure(IllegalStateException("Source folder not found."))

        if (item.isSample || rootFolder.isSample) {
            dao.renameItem(item.rootFolderId, item.itemId, cleanName, currentIsoUtc(), System.currentTimeMillis())
            return Result.success(Unit)
        }

        val scriptUrl = rootFolder.appsScriptUrl?.trim().orEmpty()
        if (scriptUrl.isNotBlank()) {
            return runCatching {
                val payload = JSONObject().apply {
                    put("action", "rename")
                    put("id", item.itemId)
                    put("name", cleanName)
                }
                appsScriptClient.postAction(scriptUrl, payload)
                dao.renameItem(item.rootFolderId, item.itemId, cleanName, currentIsoUtc(), System.currentTimeMillis())
            }
        }

        val token = resolveEffectiveOauthToken(rootFolder)
        if (token.isBlank()) {
            return Result.failure(WriteAuthRequiredException(item.webViewLink ?: rootFolder.sourceUrl))
        }

        return runCatching {
            val updated = apiService.updateFile(
                authHeader = "Bearer $token",
                fileId = item.itemId,
                body = UpdateFileRequest(name = cleanName)
            )
            dao.upsertItem(updated.toEntity(item.rootFolderId, item.parentFolderId, defaultWritable = true))
        }
    }

    suspend fun deleteDriveItem(item: DriveItemEntity, moveToTrashOnly: Boolean = true): Result<Unit> {
        val rootFolder = dao.getFolderById(item.rootFolderId)
            ?: return Result.failure(IllegalStateException("Source folder not found."))

        if (item.isSample || rootFolder.isSample) {
            dao.deleteItemAndDirectChildren(item.rootFolderId, item.itemId)
            recalcFolderStats(item.rootFolderId)
            return Result.success(Unit)
        }

        val scriptUrl = rootFolder.appsScriptUrl?.trim().orEmpty()
        if (scriptUrl.isNotBlank()) {
            return runCatching {
                val payload = JSONObject().apply {
                    put("action", if (moveToTrashOnly) "trash" else "delete")
                    put("id", item.itemId)
                }
                appsScriptClient.postAction(scriptUrl, payload)
                dao.deleteItemAndDirectChildren(item.rootFolderId, item.itemId)
                recalcFolderStats(item.rootFolderId)
            }
        }

        val token = resolveEffectiveOauthToken(rootFolder)
        if (token.isBlank()) {
            return Result.failure(WriteAuthRequiredException(item.webViewLink ?: rootFolder.sourceUrl))
        }

        return runCatching {
            if (moveToTrashOnly) {
                apiService.updateFile(
                    authHeader = "Bearer $token",
                    fileId = item.itemId,
                    body = UpdateFileRequest(trashed = true)
                )
            } else {
                apiService.deleteFile(
                    authHeader = "Bearer $token",
                    fileId = item.itemId
                )
            }
            dao.deleteItemAndDirectChildren(item.rootFolderId, item.itemId)
            recalcFolderStats(item.rootFolderId)
        }
    }

    private suspend fun recalcFolderStats(rootFolderId: String) {
        val count = dao.countAllItemsInRoot(rootFolderId)
        val size = dao.sumSizeInRoot(rootFolderId)
        dao.updateFolderStats(rootFolderId, count, size)
    }

    private suspend fun resolveEffectiveOauthToken(folder: FolderEntity): String {
        val override = folder.oauthTokenOverride?.trim().orEmpty()
        if (override.isNotBlank()) return override
        return settingsDataStore.getDefaultOauthToken()
    }

    private suspend fun resolveActiveApiKey(): String {
        val custom = settingsDataStore.getCustomApiKey()
        return if (custom.isNotBlank()) custom else buildConfigKey
    }

    private fun DriveFileDto.toEntity(
        rootFolderId: String,
        parentFolderId: String,
        defaultWritable: Boolean
    ): DriveItemEntity = DriveItemEntity(
        itemId = id,
        rootFolderId = rootFolderId,
        parentFolderId = parentFolderId,
        name = name,
        mimeType = mimeType,
        sizeBytes = size?.toLongOrNull(),
        modifiedTime = modifiedTime,
        modifiedTimestamp = DriveFormatters.parseIsoTimestamp(modifiedTime) ?: 0L,
        thumbnailLink = thumbnailLink,
        webViewLink = webViewLink ?: "https://drive.google.com/file/d/$id/view",
        webContentLink = webContentLink,
        iconLink = iconLink,
        driveId = driveId,
        canEdit = capabilities?.canEdit ?: defaultWritable,
        canRename = capabilities?.canRename ?: defaultWritable,
        canDelete = capabilities?.canDelete ?: capabilities?.canTrash ?: defaultWritable,
        canAddChildren = capabilities?.canAddChildren ?: (defaultWritable && mimeType == DRIVE_FOLDER_MIME),
        isSample = false
    )

    private fun currentIsoUtc(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
