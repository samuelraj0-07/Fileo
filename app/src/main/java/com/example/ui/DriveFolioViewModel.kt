package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ApiKeyState
import com.example.data.DriveFolioRepository
import com.example.data.WriteAuthRequiredException
import com.example.data.local.DriveItemEntity
import com.example.data.local.FolderAccessMode
import com.example.data.local.FolderEntity
import com.example.util.DriveFormatters
import com.example.util.DriveUrlParseResult
import com.example.util.DriveUrlParser
import com.example.util.FileCategory
import com.example.util.InvalidReason
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    FOLDERS,
    GALLERY,
    FILES
}

enum class FileSortField {
    NAME,
    DATE_MODIFIED,
    SIZE
}

enum class GalleryMediaFilter {
    ALL,
    PHOTOS,
    VIDEOS
}

enum class GallerySortField {
    DATE_MODIFIED,
    NAME,
    SIZE
}

internal fun filterAndSortGalleryMedia(
    media: List<DriveItemEntity>,
    folderFilter: String?,
    mediaFilter: GalleryMediaFilter,
    sortField: GallerySortField,
    ascending: Boolean
): List<DriveItemEntity> {
    val filtered = media.filter { item ->
        val matchesFolder = folderFilter == null || item.rootFolderId == folderFilter
        val matchesType = when (mediaFilter) {
            GalleryMediaFilter.ALL -> true
            GalleryMediaFilter.PHOTOS -> !DriveFormatters.isVideo(item.mimeType)
            GalleryMediaFilter.VIDEOS -> DriveFormatters.isVideo(item.mimeType)
        }
        matchesFolder && matchesType
    }
    val comparator: Comparator<DriveItemEntity> = when (sortField) {
        GallerySortField.DATE_MODIFIED -> compareBy<DriveItemEntity> { it.modifiedTimestamp }
            .thenBy { it.name.lowercase() }
        GallerySortField.NAME -> compareBy<DriveItemEntity> { it.name.lowercase() }
            .thenBy { it.modifiedTimestamp }
        GallerySortField.SIZE -> compareBy<DriveItemEntity> { it.sizeBytes ?: -1L }
            .thenBy { it.name.lowercase() }
    }
    val sorted = filtered.sortedWith(comparator)
    return if (ascending) sorted else sorted.reversed()
}

data class BreadcrumbEntry(
    val folderId: String,
    val label: String
)

data class FolderBrowseState(
    val rootFolder: FolderEntity,
    val breadcrumbs: List<BreadcrumbEntry>
) {
    val currentParentId: String get() = breadcrumbs.last().folderId
}

data class AddFolderDialogState(
    val isVisible: Boolean = false,
    val editingFolder: FolderEntity? = null,
    val urlInput: String = "",
    val nameInput: String = "",
    val driveLabelInput: String = "My Drive",
    val accessMode: String = FolderAccessMode.APPS_SCRIPT,
    val oauthTokenInput: String = "",
    val appsScriptUrlInput: String = "",
    val urlError: String? = null,
    val nameError: String? = null,
    val isSubmitting: Boolean = false
)

data class TextPromptDialogState(
    val isVisible: Boolean = false,
    val value: String = "",
    val error: String? = null,
    val targetItem: DriveItemEntity? = null,
    val isSubmitting: Boolean = false
)

sealed interface UiMessage {
    data class Text(val message: String) : UiMessage
}

@OptIn(ExperimentalCoroutinesApi::class)
class DriveFolioViewModel(
    private val repository: DriveFolioRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.FOLDERS)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen: StateFlow<Boolean> = _isSettingsOpen.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _browseState = MutableStateFlow<FolderBrowseState?>(null)
    val browseState: StateFlow<FolderBrowseState?> = _browseState.asStateFlow()

    private val _addDialog = MutableStateFlow(AddFolderDialogState())
    val addDialog: StateFlow<AddFolderDialogState> = _addDialog.asStateFlow()

    private val _createSubfolderDialog = MutableStateFlow(TextPromptDialogState())
    val createSubfolderDialog: StateFlow<TextPromptDialogState> = _createSubfolderDialog.asStateFlow()

    private val _renameItemDialog = MutableStateFlow(TextPromptDialogState())
    val renameItemDialog: StateFlow<TextPromptDialogState> = _renameItemDialog.asStateFlow()

    private val _pendingRemoveFolder = MutableStateFlow<FolderEntity?>(null)
    val pendingRemoveFolder: StateFlow<FolderEntity?> = _pendingRemoveFolder.asStateFlow()

    private val _pendingDeleteItem = MutableStateFlow<DriveItemEntity?>(null)
    val pendingDeleteItem: StateFlow<DriveItemEntity?> = _pendingDeleteItem.asStateFlow()

    private val _writeAuthRequiredUrl = MutableStateFlow<String?>(null)
    val writeAuthRequiredUrl: StateFlow<String?> = _writeAuthRequiredUrl.asStateFlow()

    private val _galleryFolderFilter = MutableStateFlow<String?>(null)
    val galleryFolderFilter: StateFlow<String?> = _galleryFolderFilter.asStateFlow()

    private val _galleryMediaFilter = MutableStateFlow(GalleryMediaFilter.ALL)
    val galleryMediaFilter: StateFlow<GalleryMediaFilter> = _galleryMediaFilter.asStateFlow()

    private val _gallerySortField = MutableStateFlow(GallerySortField.DATE_MODIFIED)
    val gallerySortField: StateFlow<GallerySortField> = _gallerySortField.asStateFlow()

    private val _gallerySortAscending = MutableStateFlow(false)
    val gallerySortAscending: StateFlow<Boolean> = _gallerySortAscending.asStateFlow()

    private val _viewerMediaList = MutableStateFlow<List<DriveItemEntity>>(emptyList())
    val viewerMediaList: StateFlow<List<DriveItemEntity>> = _viewerMediaList.asStateFlow()

    private val _viewerStartIndex = MutableStateFlow<Int?>(null)
    val viewerStartIndex: StateFlow<Int?> = _viewerStartIndex.asStateFlow()

    private val _selectedFileForSheet = MutableStateFlow<DriveItemEntity?>(null)
    val selectedFileForSheet: StateFlow<DriveItemEntity?> = _selectedFileForSheet.asStateFlow()

    private val _fileSearchQuery = MutableStateFlow("")
    val fileSearchQuery: StateFlow<String> = _fileSearchQuery.asStateFlow()

    private val _fileCategoryFilter = MutableStateFlow(FileCategory.ALL)
    val fileCategoryFilter: StateFlow<FileCategory> = _fileCategoryFilter.asStateFlow()

    private val _fileSortField = MutableStateFlow(FileSortField.NAME)
    val fileSortField: StateFlow<FileSortField> = _fileSortField.asStateFlow()

    private val _fileSortAscending = MutableStateFlow(true)
    val fileSortAscending: StateFlow<Boolean> = _fileSortAscending.asStateFlow()

    private val _driveFilterLabel = MutableStateFlow<String?>(null)
    val driveFilterLabel: StateFlow<String?> = _driveFilterLabel.asStateFlow()

    private val _messages = MutableSharedFlow<UiMessage>()
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    val folders: StateFlow<List<FolderEntity>> = repository.foldersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredFolders: StateFlow<List<FolderEntity>> = combine(
        folders,
        _driveFilterLabel
    ) { all, label ->
        if (label == null) all else all.filter { it.driveLabel == label }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val availableDriveLabels: StateFlow<List<String>> = combine(folders, _driveFilterLabel) { list, _ ->
        list.map { it.driveLabel }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val apiKeyState: StateFlow<ApiKeyState> = repository.apiKeyStateFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ApiKeyState("", com.example.data.ApiKeySource.NONE, "", false)
        )

    val folderThumbnails: StateFlow<Map<String, List<DriveItemEntity>>> =
        repository.folderThumbnailsMapFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val allMedia: StateFlow<List<DriveItemEntity>> = repository.allMediaFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allNonMediaFiles: StateFlow<List<DriveItemEntity>> = repository.allNonMediaFilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folderNameLookup: StateFlow<Map<String, String>> = folders
        .combine(repository.allItemsFlow) { folderList, _ ->
            folderList.associate { it.folderId to it.customName }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val filteredGalleryMedia: StateFlow<List<DriveItemEntity>> = combine(
        allMedia,
        _galleryFolderFilter,
        _galleryMediaFilter,
        _gallerySortField,
        _gallerySortAscending
    ) { media, folderFilter, mediaFilter, sortField, ascending ->
        filterAndSortGalleryMedia(media, folderFilter, mediaFilter, sortField, ascending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredFiles: StateFlow<List<DriveItemEntity>> = combine(
        allNonMediaFiles,
        _fileSearchQuery,
        _fileCategoryFilter,
        _fileSortField,
        _fileSortAscending
    ) { files, query, category, sortField, ascending ->
        val trimmedQuery = query.trim().lowercase()
        val filtered = files.filter { file ->
            val matchesQuery = trimmedQuery.isEmpty() || file.name.lowercase().contains(trimmedQuery)
            val matchesCategory = category == FileCategory.ALL ||
                DriveFormatters.categorize(file.mimeType, file.name) == category
            matchesQuery && matchesCategory
        }
        val sorted = when (sortField) {
            FileSortField.NAME -> filtered.sortedBy { it.name.lowercase() }
            FileSortField.DATE_MODIFIED -> filtered.sortedBy { it.modifiedTimestamp }
            FileSortField.SIZE -> filtered.sortedBy { it.sizeBytes ?: -1L }
        }
        if (ascending) sorted else sorted.reversed()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currentFolderItems: StateFlow<List<DriveItemEntity>> = _browseState
        .flatMapLatest { state ->
            if (state == null) {
                flowOf(emptyList())
            } else {
                repository.observeItemsInFolder(state.rootFolder.folderId, state.currentParentId)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeededIfNeeded()
        }
        viewModelScope.launch {
            folders.collect { list ->
                val active = _browseState.value ?: return@collect
                val updated = list.find { it.folderId == active.rootFolder.folderId }
                if (updated == null) {
                    _browseState.value = null
                } else {
                    val updatedCrumbs = active.breadcrumbs.mapIndexed { idx, entry ->
                        if (idx == 0) entry.copy(label = updated.customName) else entry
                    }
                    _browseState.value = active.copy(
                        rootFolder = updated,
                        breadcrumbs = updatedCrumbs
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectDriveFilter(label: String?) {
        _driveFilterLabel.value = label
    }

    fun openSettings() {
        _isSettingsOpen.value = true
    }

    fun closeSettings() {
        _isSettingsOpen.value = false
    }

    fun dismissWriteAuthDialog() {
        _writeAuthRequiredUrl.value = null
    }

    fun openFolder(folder: FolderEntity) {
        _browseState.value = FolderBrowseState(
            rootFolder = folder,
            breadcrumbs = listOf(BreadcrumbEntry(folder.folderId, folder.customName))
        )
        val hasCreds = !folder.appsScriptUrl.isNullOrBlank() ||
            !folder.oauthTokenOverride.isNullOrBlank() ||
            apiKeyState.value.isLiveMode
        if (!folder.isSample && hasCreds && folder.appsScriptUrl.isNullOrBlank()) {
            refreshSingleFolder(folder.folderId, folder.folderId)
        }
    }

    fun openSubfolder(item: DriveItemEntity) {
        val current = _browseState.value ?: return
        _browseState.value = current.copy(
            breadcrumbs = current.breadcrumbs + BreadcrumbEntry(item.itemId, item.name)
        )
        val hasCreds = !current.rootFolder.oauthTokenOverride.isNullOrBlank() || apiKeyState.value.isLiveMode
        if (!current.rootFolder.isSample && current.rootFolder.appsScriptUrl.isNullOrBlank() && hasCreds) {
            refreshSingleFolder(current.rootFolder.folderId, item.itemId)
        }
    }

    fun navigateToBreadcrumb(index: Int) {
        val current = _browseState.value ?: return
        if (index in current.breadcrumbs.indices) {
            _browseState.value = current.copy(
                breadcrumbs = current.breadcrumbs.take(index + 1)
            )
        }
    }

    fun popFolderBackStack(): Boolean {
        val current = _browseState.value ?: return false
        return if (current.breadcrumbs.size > 1) {
            _browseState.value = current.copy(
                breadcrumbs = current.breadcrumbs.dropLast(1)
            )
            true
        } else {
            _browseState.value = null
            true
        }
    }

    fun showAddFolderDialog() {
        _addDialog.value = AddFolderDialogState(isVisible = true)
    }

    fun showRenameFolderDialog(folder: FolderEntity) {
        _addDialog.value = AddFolderDialogState(
            isVisible = true,
            editingFolder = folder,
            urlInput = folder.sourceUrl,
            nameInput = folder.customName,
            driveLabelInput = folder.driveLabel,
            accessMode = folder.accessMode,
            oauthTokenInput = folder.oauthTokenOverride.orEmpty(),
            appsScriptUrlInput = folder.appsScriptUrl.orEmpty()
        )
    }

    fun dismissFolderDialog() {
        _addDialog.value = AddFolderDialogState(isVisible = false)
    }

    fun updateDialogUrl(value: String) {
        val detectedScript = DriveUrlParser.isAppsScriptUrl(value)
        _addDialog.value = _addDialog.value.copy(
            urlInput = value,
            urlError = null,
            accessMode = if (detectedScript) FolderAccessMode.APPS_SCRIPT else _addDialog.value.accessMode,
            appsScriptUrlInput = if (detectedScript) value.trim() else _addDialog.value.appsScriptUrlInput
        )
    }

    fun updateDialogName(value: String) {
        _addDialog.value = _addDialog.value.copy(nameInput = value, nameError = null)
    }

    fun updateDialogDriveLabel(value: String) {
        _addDialog.value = _addDialog.value.copy(driveLabelInput = value)
    }

    fun updateDialogAccessMode(mode: String) {
        _addDialog.value = _addDialog.value.copy(accessMode = mode)
    }

    fun updateDialogOauthToken(value: String) {
        _addDialog.value = _addDialog.value.copy(oauthTokenInput = value)
    }

    fun updateDialogAppsScriptUrl(value: String) {
        _addDialog.value = _addDialog.value.copy(appsScriptUrlInput = value)
    }

    fun submitFolderDialog() {
        val dialog = _addDialog.value
        val trimmedName = dialog.nameInput.trim()

        if (dialog.editingFolder != null) {
            if (trimmedName.isEmpty()) {
                _addDialog.value = dialog.copy(nameError = "Enter a display name for this folder.")
                return
            }
            viewModelScope.launch {
                repository.updateFolderSettings(
                    folderId = dialog.editingFolder.folderId,
                    newName = trimmedName,
                    driveLabel = dialog.driveLabelInput,
                    accessMode = dialog.accessMode,
                    oauthTokenOverride = dialog.oauthTokenInput,
                    appsScriptUrl = dialog.appsScriptUrlInput
                )
                _addDialog.value = AddFolderDialogState(isVisible = false)
                _messages.emit(UiMessage.Text("Updated \"$trimmedName\"."))
            }
            return
        }

        val parseResult = DriveUrlParser.parseFolderUrl(dialog.urlInput)
        val urlErr = when (parseResult) {
            is DriveUrlParseResult.Invalid -> when (parseResult.reason) {
                InvalidReason.EMPTY -> "Paste a Drive folder URL or Apps Script Web App URL."
                InvalidReason.BAD_FORMAT -> "Use a Drive folder link or script.google.com/macros/s/.../exec URL."
            }
            is DriveUrlParseResult.Valid -> null
        }
        val nameErr = if (trimmedName.isEmpty()) "Enter a display name for this folder." else null

        if (urlErr != null || nameErr != null) {
            _addDialog.value = dialog.copy(urlError = urlErr, nameError = nameErr)
            return
        }

        val valid = parseResult as DriveUrlParseResult.Valid
        val resolvedScriptUrl = if (valid.isAppsScript) {
            valid.normalizedUrl
        } else {
            dialog.appsScriptUrlInput.trim().takeIf { it.isNotBlank() }
        }
        _addDialog.value = dialog.copy(isSubmitting = true)
        viewModelScope.launch {
            val result = repository.addFolderLink(
                folderId = valid.folderId,
                normalizedUrl = valid.normalizedUrl,
                customName = trimmedName,
                driveLabel = dialog.driveLabelInput,
                accessMode = if (resolvedScriptUrl != null) FolderAccessMode.APPS_SCRIPT else dialog.accessMode,
                oauthTokenOverride = dialog.oauthTokenInput,
                appsScriptUrl = resolvedScriptUrl
            )
            result.onSuccess {
                _addDialog.value = AddFolderDialogState(isVisible = false)
                val hasCreds = !resolvedScriptUrl.isNullOrBlank() ||
                    dialog.oauthTokenInput.isNotBlank() ||
                    apiKeyState.value.isLiveMode
                val suffix = if (hasCreds) "" else " (Add Apps Script URL, API key, or OAuth token to sync)"
                _messages.emit(UiMessage.Text("Added \"$trimmedName\"$suffix"))
            }.onFailure { err ->
                val dupMsg = if (err.message == "DUPLICATE") {
                    "This folder/script URL is already added."
                } else {
                    "Unable to save folder link."
                }
                _addDialog.value = dialog.copy(isSubmitting = false, urlError = dupMsg)
            }
        }
    }

    // Create Subfolder
    fun showCreateSubfolderDialog() {
        _createSubfolderDialog.value = TextPromptDialogState(isVisible = true)
    }

    fun updateCreateSubfolderName(value: String) {
        _createSubfolderDialog.value = _createSubfolderDialog.value.copy(value = value, error = null)
    }

    fun dismissCreateSubfolderDialog() {
        _createSubfolderDialog.value = TextPromptDialogState(isVisible = false)
    }

    fun submitCreateSubfolder() {
        val browse = _browseState.value ?: return
        val name = _createSubfolderDialog.value.value.trim()
        if (name.isEmpty()) {
            _createSubfolderDialog.value = _createSubfolderDialog.value.copy(error = "Enter a subfolder name.")
            return
        }
        _createSubfolderDialog.value = _createSubfolderDialog.value.copy(isSubmitting = true)
        viewModelScope.launch {
            val res = repository.createSubfolder(browse.rootFolder.folderId, browse.currentParentId, name)
            _createSubfolderDialog.value = TextPromptDialogState(isVisible = false)
            res.onSuccess {
                val suffix = if (browse.rootFolder.isSample) " (Preview Mode)" else ""
                _messages.emit(UiMessage.Text("Created folder \"$name\"$suffix"))
            }.onFailure { err ->
                handleWriteError(err, "Could not create subfolder.")
            }
        }
    }

    // Upload File / Photo from Android Photo Picker or SAF
    fun uploadPickedUris(context: Context, uris: List<Uri>) {
        val browse = _browseState.value ?: return
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isUploading.value = true
            var successCount = 0
            for (uri in uris) {
                val res = repository.uploadUriToFolder(
                    context = context,
                    rootFolderId = browse.rootFolder.folderId,
                    parentFolderId = browse.currentParentId,
                    uri = uri
                )
                if (res.isSuccess) {
                    successCount++
                } else {
                    val err = res.exceptionOrNull()
                    if (err is WriteAuthRequiredException) {
                        _isUploading.value = false
                        _writeAuthRequiredUrl.value = err.folderWebUrl
                        return@launch
                    } else {
                        _messages.emit(UiMessage.Text(err?.message ?: "Upload failed."))
                    }
                }
            }
            _isUploading.value = false
            if (successCount > 0) {
                val suffix = if (browse.rootFolder.isSample) " (Preview Mode)" else ""
                _messages.emit(UiMessage.Text("Uploaded $successCount item${if (successCount == 1) "" else "s"}$suffix"))
            }
        }
    }

    // Rename File / Subfolder
    fun showRenameItemDialog(item: DriveItemEntity) {
        _selectedFileForSheet.value = null
        _renameItemDialog.value = TextPromptDialogState(
            isVisible = true,
            value = item.name,
            targetItem = item
        )
    }

    fun updateRenameItemValue(value: String) {
        _renameItemDialog.value = _renameItemDialog.value.copy(value = value, error = null)
    }

    fun dismissRenameItemDialog() {
        _renameItemDialog.value = TextPromptDialogState(isVisible = false)
    }

    fun submitRenameItem() {
        val dialog = _renameItemDialog.value
        val item = dialog.targetItem ?: return
        val newName = dialog.value.trim()
        if (newName.isEmpty()) {
            _renameItemDialog.value = dialog.copy(error = "Enter a new name.")
            return
        }
        _renameItemDialog.value = dialog.copy(isSubmitting = true)
        viewModelScope.launch {
            val res = repository.renameDriveItem(item, newName)
            _renameItemDialog.value = TextPromptDialogState(isVisible = false)
            res.onSuccess {
                // Keep media viewer list updated if open
                _viewerMediaList.value = _viewerMediaList.value.map {
                    if (it.rootFolderId == item.rootFolderId && it.itemId == item.itemId) it.copy(name = newName) else it
                }
                _messages.emit(UiMessage.Text("Renamed to \"$newName\"."))
            }.onFailure { err ->
                handleWriteError(err, "Could not rename item.")
            }
        }
    }

    // Delete / Trash File or Subfolder
    fun requestDeleteItem(item: DriveItemEntity) {
        _selectedFileForSheet.value = null
        _pendingDeleteItem.value = item
    }

    fun cancelDeleteItem() {
        _pendingDeleteItem.value = null
    }

    fun confirmDeleteItem(moveToTrashOnly: Boolean = true) {
        val target = _pendingDeleteItem.value ?: return
        _pendingDeleteItem.value = null
        viewModelScope.launch {
            val res = repository.deleteDriveItem(target, moveToTrashOnly)
            res.onSuccess {
                _viewerMediaList.value = _viewerMediaList.value.filterNot {
                    it.rootFolderId == target.rootFolderId && it.itemId == target.itemId
                }
                if (_viewerMediaList.value.isEmpty()) _viewerStartIndex.value = null
                val verb = if (moveToTrashOnly) "Moved to trash" else "Deleted"
                _messages.emit(UiMessage.Text("$verb: \"${target.name}\""))
            }.onFailure { err ->
                handleWriteError(err, "Could not remove item.")
            }
        }
    }

    private suspend fun handleWriteError(err: Throwable, fallback: String) {
        if (err is WriteAuthRequiredException) {
            _writeAuthRequiredUrl.value = err.folderWebUrl
        } else {
            _messages.emit(UiMessage.Text(err.message ?: fallback))
        }
    }

    fun requestRemoveFolder(folder: FolderEntity) {
        _pendingRemoveFolder.value = folder
    }

    fun cancelRemoveFolder() {
        _pendingRemoveFolder.value = null
    }

    fun confirmRemoveFolder() {
        val target = _pendingRemoveFolder.value ?: return
        _pendingRemoveFolder.value = null
        viewModelScope.launch {
            repository.deleteFolder(target.folderId)
            if (_galleryFolderFilter.value == target.folderId) {
                _galleryFolderFilter.value = null
            }
            _messages.emit(UiMessage.Text("Removed \"${target.customName}\" shortcut."))
        }
    }

    fun refreshAll() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.refreshAllFolders()
            _isRefreshing.value = false
            _messages.emit(
                UiMessage.Text(
                    if (apiKeyState.value.isLiveMode) "All folders refreshed."
                    else "Preview Mode active — add an API key or OAuth token to sync live drives."
                )
            )
        }
    }

    fun refreshSingleFolder(rootFolderId: String, parentFolderId: String = rootFolderId) {
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.syncFolderContents(rootFolderId, parentFolderId, loadNextPage = false)
            _isRefreshing.value = false
        }
    }

    fun loadNextPageForCurrentFolder() {
        val browse = _browseState.value ?: return
        if (browse.rootFolder.nextPageToken.isNullOrBlank() || _isLoadingMore.value) return
        viewModelScope.launch {
            _isLoadingMore.value = true
            repository.syncFolderContents(
                rootFolderId = browse.rootFolder.folderId,
                parentFolderId = browse.currentParentId,
                loadNextPage = true
            )
            _isLoadingMore.value = false
        }
    }

    fun selectGalleryFolderFilter(folderId: String?) {
        _galleryFolderFilter.value = folderId
    }

    fun selectGalleryMediaFilter(filter: GalleryMediaFilter) {
        _galleryMediaFilter.value = filter
    }

    fun selectGallerySort(field: GallerySortField) {
        if (_gallerySortField.value == field) {
            _gallerySortAscending.value = !_gallerySortAscending.value
        } else {
            _gallerySortField.value = field
            // Name defaults A-Z (ascending); Date and Size default newest/largest first (descending).
            _gallerySortAscending.value = (field == GallerySortField.NAME)
        }
    }

    fun openMediaViewer(items: List<DriveItemEntity>, tappedItem: DriveItemEntity) {
        val index = items.indexOfFirst {
            it.rootFolderId == tappedItem.rootFolderId && it.itemId == tappedItem.itemId
        }.coerceAtLeast(0)
        _viewerMediaList.value = items
        _viewerStartIndex.value = index
    }

    fun closeMediaViewer() {
        _viewerStartIndex.value = null
    }

    fun openFileMetadata(item: DriveItemEntity) {
        _selectedFileForSheet.value = item
    }

    fun dismissFileMetadata() {
        _selectedFileForSheet.value = null
    }

    fun updateFileSearchQuery(query: String) {
        _fileSearchQuery.value = query
    }

    fun selectFileCategory(category: FileCategory) {
        _fileCategoryFilter.value = category
    }

    fun selectFileSort(field: FileSortField) {
        if (_fileSortField.value == field) {
            _fileSortAscending.value = !_fileSortAscending.value
        } else {
            _fileSortField.value = field
            _fileSortAscending.value = field == FileSortField.NAME
        }
    }

    fun saveApiKey(key: String) {
        viewModelScope.launch {
            repository.saveCustomApiKey(key)
            _messages.emit(
                UiMessage.Text(
                    if (key.isBlank()) "Cleared custom Drive API key."
                    else "Drive API key saved securely on device."
                )
            )
        }
    }

    fun saveDefaultOauthToken(token: String) {
        viewModelScope.launch {
            repository.saveDefaultOauthToken(token)
            _messages.emit(
                UiMessage.Text(
                    if (token.isBlank()) "Cleared default OAuth token."
                    else "Default OAuth access token saved securely on device."
                )
            )
        }
    }

    fun restoreSampleFolders() {
        viewModelScope.launch {
            repository.restoreSampleFolders()
            _messages.emit(UiMessage.Text("Sample folders restored."))
        }
    }

    fun removeSampleFolders() {
        viewModelScope.launch {
            repository.removeSampleFolders()
            _messages.emit(UiMessage.Text("Sample folders removed."))
        }
    }

    fun emitMessage(text: String) {
        viewModelScope.launch {
            _messages.emit(UiMessage.Text(text))
        }
    }

    class Factory(private val repository: DriveFolioRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DriveFolioViewModel(repository) as T
        }
    }
}
