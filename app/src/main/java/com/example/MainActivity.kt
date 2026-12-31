package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.DriveFolioViewModel
import com.example.ui.UiMessage
import com.example.ui.components.AddOrRenameFolderDialog
import com.example.ui.components.ConfirmDeleteItemDialog
import com.example.ui.components.ConfirmRemoveFolderDialog
import com.example.ui.components.FileMetadataSheet
import com.example.ui.components.TextPromptDialog
import com.example.ui.components.WriteAuthRequiredDialog
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.MediaViewerOverlay
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DriveFolioTheme
import com.example.util.DownloadOutcome
import com.example.util.ExternalFileActions

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as DriveFolioApp).container.repository
        setContent {
            DriveFolioTheme {
                val vm: DriveFolioViewModel = viewModel(
                    factory = DriveFolioViewModel.Factory(repository)
                )
                DriveFolioRoot(vm)
            }
        }
    }
}

private data class NavTabItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    NavTabItem(
        tab = AppTab.FOLDERS,
        labelRes = R.string.nav_folders,
        selectedIcon = Icons.Filled.Folder,
        unselectedIcon = Icons.Outlined.Folder,
        testTag = "nav_tab_folders"
    ),
    NavTabItem(
        tab = AppTab.GALLERY,
        labelRes = R.string.nav_gallery,
        selectedIcon = Icons.Filled.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
        testTag = "nav_tab_gallery"
    ),
    NavTabItem(
        tab = AppTab.FILES,
        labelRes = R.string.nav_files,
        selectedIcon = Icons.Filled.InsertDriveFile,
        unselectedIcon = Icons.Outlined.InsertDriveFile,
        testTag = "nav_tab_files"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriveFolioRoot(vm: DriveFolioViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Zero-permission Android Photo Picker & SAF document picker for real uploads
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            vm.uploadPickedUris(context, uris)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            vm.uploadPickedUris(context, uris)
        }
    }

    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val isSettingsOpen by vm.isSettingsOpen.collectAsStateWithLifecycle()
    val allFolders by vm.folders.collectAsStateWithLifecycle()
    val filteredFolders by vm.filteredFolders.collectAsStateWithLifecycle()
    val driveLabels by vm.availableDriveLabels.collectAsStateWithLifecycle()
    val selectedDriveLabel by vm.driveFilterLabel.collectAsStateWithLifecycle()
    val thumbnailsMap by vm.folderThumbnails.collectAsStateWithLifecycle()
    val allMedia by vm.allMedia.collectAsStateWithLifecycle()
    val allFiles by vm.allNonMediaFiles.collectAsStateWithLifecycle()
    val filteredMedia by vm.filteredGalleryMedia.collectAsStateWithLifecycle()
    val filteredFiles by vm.filteredFiles.collectAsStateWithLifecycle()
    val folderNameLookup by vm.folderNameLookup.collectAsStateWithLifecycle()
    val apiKeyState by vm.apiKeyState.collectAsStateWithLifecycle()
    val browseState by vm.browseState.collectAsStateWithLifecycle()
    val currentFolderItems by vm.currentFolderItems.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val isUploading by vm.isUploading.collectAsStateWithLifecycle()
    val isLoadingMore by vm.isLoadingMore.collectAsStateWithLifecycle()
    val addDialog by vm.addDialog.collectAsStateWithLifecycle()
    val createSubfolderDialog by vm.createSubfolderDialog.collectAsStateWithLifecycle()
    val renameItemDialog by vm.renameItemDialog.collectAsStateWithLifecycle()
    val pendingRemove by vm.pendingRemoveFolder.collectAsStateWithLifecycle()
    val pendingDeleteItem by vm.pendingDeleteItem.collectAsStateWithLifecycle()
    val writeAuthRequiredUrl by vm.writeAuthRequiredUrl.collectAsStateWithLifecycle()
    val galleryFolderFilter by vm.galleryFolderFilter.collectAsStateWithLifecycle()
    val galleryMediaFilter by vm.galleryMediaFilter.collectAsStateWithLifecycle()
    val gallerySortField by vm.gallerySortField.collectAsStateWithLifecycle()
    val gallerySortAscending by vm.gallerySortAscending.collectAsStateWithLifecycle()
    val viewerMediaList by vm.viewerMediaList.collectAsStateWithLifecycle()
    val viewerStartIndex by vm.viewerStartIndex.collectAsStateWithLifecycle()
    val selectedFileForSheet by vm.selectedFileForSheet.collectAsStateWithLifecycle()
    val fileSearchQuery by vm.fileSearchQuery.collectAsStateWithLifecycle()
    val fileCategoryFilter by vm.fileCategoryFilter.collectAsStateWithLifecycle()
    val fileSortField by vm.fileSortField.collectAsStateWithLifecycle()
    val fileSortAscending by vm.fileSortAscending.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            when (msg) {
                is UiMessage.Text -> snackbarHostState.showSnackbar(msg.message)
            }
        }
    }

    val handleOpenExternal: (String?) -> Unit = { url ->
        if (!ExternalFileActions.openInBrowser(context, url)) {
            vm.emitMessage(context.getString(R.string.msg_open_failed))
        }
    }

    val handleDownload: (com.example.data.local.DriveItemEntity) -> Unit = { item ->
        when (ExternalFileActions.enqueueDownload(context, item, apiKeyState.activeKey)) {
            DownloadOutcome.Started -> vm.emitMessage(context.getString(R.string.msg_download_started))
            DownloadOutcome.SamplePreview -> vm.emitMessage(context.getString(R.string.msg_download_preview))
            DownloadOutcome.OpenedInBrowser -> vm.emitMessage("Opened in browser to export or download.")
            DownloadOutcome.Failed -> vm.emitMessage(context.getString(R.string.msg_download_failed))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!isSettingsOpen && browseState == null) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            title = {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            },
                            actions = {
                                val hasAppsScript = allFolders.any { !it.appsScriptUrl.isNullOrBlank() }
                                val isLiveAny = apiKeyState.isLiveMode || hasAppsScript
                                val hasWriteAny = apiKeyState.hasDefaultWriteToken || hasAppsScript ||
                                    allFolders.any { !it.oauthTokenOverride.isNullOrBlank() }
                                Surface(
                                    onClick = { vm.openSettings() },
                                    shape = CircleShape,
                                    color = if (isLiveAny) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .testTag("mode_status_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isLiveAny) {
                                                Icons.Rounded.CloudDone
                                            } else {
                                                Icons.Rounded.Visibility
                                            },
                                            contentDescription = null,
                                            tint = if (isLiveAny) {
                                                MaterialTheme.colorScheme.onTertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = when {
                                                hasWriteAny -> "Live R/W"
                                                isLiveAny -> "Live Read"
                                                else -> stringResource(R.string.badge_preview_mode)
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = if (isLiveAny) {
                                                MaterialTheme.colorScheme.onTertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            }
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { vm.openSettings() },
                                    modifier = Modifier.testTag("top_bar_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = stringResource(R.string.cd_settings)
                                    )
                                }
                            }
                        )
                    }
                },
                floatingActionButton = {
                    if (!isSettingsOpen && browseState == null) {
                        FloatingActionButton(
                            onClick = { vm.showAddFolderDialog() },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_folder_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_folder)
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useNavRail && !isSettingsOpen) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            navTabs.forEach { item ->
                                val selected = selectedTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { vm.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail && !isSettingsOpen) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Spacer(Modifier.width(4.dp))
                            navTabs.forEach { item ->
                                val selected = selectedTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { vm.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    if (isSettingsOpen) {
                        SettingsScreen(
                            apiKeyState = apiKeyState,
                            onBack = { vm.closeSettings() },
                            onSaveApiKey = { vm.saveApiKey(it) },
                            onSaveOauthToken = { vm.saveDefaultOauthToken(it) },
                            onRestoreSamples = { vm.restoreSampleFolders() },
                            onRemoveSamples = { vm.removeSampleFolders() }
                        )
                    } else {
                        Crossfade(
                            targetState = selectedTab,
                            label = "main_tab_crossfade",
                            modifier = Modifier.weight(1f)
                        ) { tab ->
                            when (tab) {
                                AppTab.FOLDERS -> FoldersScreen(
                                    folders = filteredFolders,
                                    driveLabels = driveLabels,
                                    selectedDriveLabel = selectedDriveLabel,
                                    thumbnailsMap = thumbnailsMap,
                                    mediaCount = allMedia.size,
                                    fileCount = allFiles.size,
                                    apiKeyState = apiKeyState,
                                    browseState = browseState,
                                    currentFolderItems = currentFolderItems,
                                    isRefreshing = isRefreshing,
                                    isUploading = isUploading,
                                    isLoadingMore = isLoadingMore,
                                    onSelectDriveLabel = { vm.selectDriveFilter(it) },
                                    onRefreshAll = { vm.refreshAll() },
                                    onRefreshFolder = { vm.refreshSingleFolder(it.folderId, it.folderId) },
                                    onOpenFolder = { vm.openFolder(it) },
                                    onOpenSubfolder = { vm.openSubfolder(it) },
                                    onBreadcrumbClick = { vm.navigateToBreadcrumb(it) },
                                    onPopBackStack = { vm.popFolderBackStack() },
                                    onAddFolderClick = { vm.showAddFolderDialog() },
                                    onRenameFolder = { vm.showRenameFolderDialog(it) },
                                    onRemoveFolder = { vm.requestRemoveFolder(it) },
                                    onOpenFolderExternally = { handleOpenExternal(it.sourceUrl) },
                                    onCopyFolderLink = {
                                        ExternalFileActions.copyToClipboard(context, it.customName, it.sourceUrl)
                                        vm.emitMessage(context.getString(R.string.msg_link_copied))
                                    },
                                    onOpenMedia = { list, tapped -> vm.openMediaViewer(list, tapped) },
                                    onOpenFileDetails = { vm.openFileMetadata(it) },
                                    onCreateSubfolderClick = { vm.showCreateSubfolderDialog() },
                                    onUploadMediaClick = {
                                        mediaPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    onUploadFileClick = {
                                        documentPickerLauncher.launch(arrayOf("*/*"))
                                    },
                                    onRenameItem = { vm.showRenameItemDialog(it) },
                                    onDeleteItem = { vm.requestDeleteItem(it) },
                                    onLoadMore = { vm.loadNextPageForCurrentFolder() },
                                    onOpenSettings = { vm.openSettings() }
                                )

                                AppTab.GALLERY -> GalleryScreen(
                                    folders = allFolders,
                                    mediaItems = filteredMedia,
                                    selectedFolderId = galleryFolderFilter,
                                    selectedMediaFilter = galleryMediaFilter,
                                    sortField = gallerySortField,
                                    sortAscending = gallerySortAscending,
                                    isRefreshing = isRefreshing,
                                    onSelectFolder = { vm.selectGalleryFolderFilter(it) },
                                    onSelectMediaFilter = { vm.selectGalleryMediaFilter(it) },
                                    onSelectSort = { vm.selectGallerySort(it) },
                                    onRefresh = { vm.refreshAll() },
                                    onMediaClick = { list, tapped -> vm.openMediaViewer(list, tapped) },
                                    onAddFolderClick = { vm.showAddFolderDialog() }
                                )

                                AppTab.FILES -> FilesScreen(
                                    files = filteredFiles,
                                    folderNameLookup = folderNameLookup,
                                    searchQuery = fileSearchQuery,
                                    selectedCategory = fileCategoryFilter,
                                    sortField = fileSortField,
                                    sortAscending = fileSortAscending,
                                    isRefreshing = isRefreshing,
                                    onSearchChange = { vm.updateFileSearchQuery(it) },
                                    onSelectCategory = { vm.selectFileCategory(it) },
                                    onSelectSort = { vm.selectFileSort(it) },
                                    onRefresh = { vm.refreshAll() },
                                    onFileClick = { vm.openFileMetadata(it) }
                                )
                            }
                        }
                    }
                }
            }
        }

        MediaViewerOverlay(
            mediaItems = viewerMediaList,
            startIndex = viewerStartIndex,
            folderNameLookup = folderNameLookup,
            activeApiKey = apiKeyState.activeKey,
            onClose = { vm.closeMediaViewer() },
            onShowDetails = { vm.openFileMetadata(it) },
            onOpenExternally = { handleOpenExternal(it.webViewLink) },
            onDownload = handleDownload
        )

        AddOrRenameFolderDialog(
            state = addDialog,
            onUrlChange = { vm.updateDialogUrl(it) },
            onNameChange = { vm.updateDialogName(it) },
            onDriveLabelChange = { vm.updateDialogDriveLabel(it) },
            onAccessModeChange = { vm.updateDialogAccessMode(it) },
            onOauthTokenChange = { vm.updateDialogOauthToken(it) },
            onAppsScriptUrlChange = { vm.updateDialogAppsScriptUrl(it) },
            onDismiss = { vm.dismissFolderDialog() },
            onSubmit = { vm.submitFolderDialog() }
        )

        TextPromptDialog(
            title = "Create New Subfolder",
            label = "Subfolder Name",
            confirmText = "Create",
            state = createSubfolderDialog,
            onValueChange = { vm.updateCreateSubfolderName(it) },
            onDismiss = { vm.dismissCreateSubfolderDialog() },
            onConfirm = { vm.submitCreateSubfolder() }
        )

        TextPromptDialog(
            title = "Rename Item",
            label = "New Name",
            confirmText = "Save",
            state = renameItemDialog,
            onValueChange = { vm.updateRenameItemValue(it) },
            onDismiss = { vm.dismissRenameItemDialog() },
            onConfirm = { vm.submitRenameItem() }
        )

        ConfirmRemoveFolderDialog(
            folder = pendingRemove,
            onCancel = { vm.cancelRemoveFolder() },
            onConfirm = { vm.confirmRemoveFolder() }
        )

        ConfirmDeleteItemDialog(
            item = pendingDeleteItem,
            onCancel = { vm.cancelDeleteItem() },
            onMoveToTrash = { vm.confirmDeleteItem(moveToTrashOnly = true) },
            onDeletePermanently = { vm.confirmDeleteItem(moveToTrashOnly = false) }
        )

        WriteAuthRequiredDialog(
            webUrl = writeAuthRequiredUrl,
            onDismiss = { vm.dismissWriteAuthDialog() },
            onOpenInDrive = { handleOpenExternal(it) },
            onOpenSettings = { vm.openSettings() }
        )

        val sheetFolder = selectedFileForSheet?.let { item ->
            allFolders.find { it.folderId == item.rootFolderId }
        }
        FileMetadataSheet(
            item = selectedFileForSheet,
            sourceFolderName = sheetFolder?.customName ?: "Shared Folder",
            sourceDriveLabel = sheetFolder?.driveLabel ?: "Google Drive",
            onDismiss = { vm.dismissFileMetadata() },
            onOpenExternally = { handleOpenExternal(it.webViewLink) },
            onDownload = handleDownload,
            onRename = { vm.showRenameItemDialog(it) },
            onDelete = { vm.requestDeleteItem(it) },
            onCopyLink = {
                if (!it.webViewLink.isNullOrBlank()) {
                    ExternalFileActions.copyToClipboard(context, it.name, it.webViewLink)
                    vm.emitMessage(context.getString(R.string.msg_link_copied))
                }
            }
        )
    }
}
