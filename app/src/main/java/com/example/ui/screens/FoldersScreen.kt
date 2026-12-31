package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ApiKeyState
import com.example.data.local.DriveItemEntity
import com.example.data.local.FolderAccessMode
import com.example.data.local.FolderEntity
import com.example.data.local.FolderSyncStatus
import com.example.ui.FolderBrowseState
import com.example.ui.components.DriveThumbnail
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FolderStatusBadge
import com.example.ui.components.MimeIconBadge
import com.example.ui.theme.GlacierAccent
import com.example.ui.theme.MineralTeal
import com.example.ui.theme.MineralTealDark
import com.example.util.DriveFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoldersScreen(
    folders: List<FolderEntity>,
    driveLabels: List<String>,
    selectedDriveLabel: String?,
    thumbnailsMap: Map<String, List<DriveItemEntity>>,
    mediaCount: Int,
    fileCount: Int,
    apiKeyState: ApiKeyState,
    browseState: FolderBrowseState?,
    currentFolderItems: List<DriveItemEntity>,
    isRefreshing: Boolean,
    isUploading: Boolean,
    isLoadingMore: Boolean,
    onSelectDriveLabel: (String?) -> Unit,
    onRefreshAll: () -> Unit,
    onRefreshFolder: (FolderEntity) -> Unit,
    onOpenFolder: (FolderEntity) -> Unit,
    onOpenSubfolder: (DriveItemEntity) -> Unit,
    onBreadcrumbClick: (Int) -> Unit,
    onPopBackStack: () -> Unit,
    onAddFolderClick: () -> Unit,
    onRenameFolder: (FolderEntity) -> Unit,
    onRemoveFolder: (FolderEntity) -> Unit,
    onOpenFolderExternally: (FolderEntity) -> Unit,
    onCopyFolderLink: (FolderEntity) -> Unit,
    onOpenMedia: (List<DriveItemEntity>, DriveItemEntity) -> Unit,
    onOpenFileDetails: (DriveItemEntity) -> Unit,
    onCreateSubfolderClick: () -> Unit,
    onUploadMediaClick: () -> Unit,
    onUploadFileClick: () -> Unit,
    onRenameItem: (DriveItemEntity) -> Unit,
    onDeleteItem: (DriveItemEntity) -> Unit,
    onLoadMore: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (browseState != null) {
        BackHandler(enabled = true) { onPopBackStack() }
        FolderBrowserContent(
            browseState = browseState,
            items = currentFolderItems,
            isRefreshing = isRefreshing,
            isUploading = isUploading,
            isLoadingMore = isLoadingMore,
            onRefresh = { onRefreshFolder(browseState.rootFolder) },
            onBack = onPopBackStack,
            onBreadcrumbClick = onBreadcrumbClick,
            onSubfolderClick = onOpenSubfolder,
            onMediaClick = { tapped ->
                val mediaOnly = currentFolderItems.filter { DriveFormatters.isMedia(it.mimeType) }
                onOpenMedia(mediaOnly, tapped)
            },
            onFileClick = onOpenFileDetails,
            onCreateSubfolderClick = onCreateSubfolderClick,
            onUploadMediaClick = onUploadMediaClick,
            onUploadFileClick = onUploadFileClick,
            onRenameItem = onRenameItem,
            onDeleteItem = onDeleteItem,
            onLoadMore = onLoadMore,
            onOpenExternally = { onOpenFolderExternally(browseState.rootFolder) },
            modifier = modifier
        )
        return
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefreshAll,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val hasAppsScript = folders.any { !it.appsScriptUrl.isNullOrBlank() }
            val hasWriteAny = apiKeyState.hasDefaultWriteToken || hasAppsScript ||
                folders.any { !it.oauthTokenOverride.isNullOrBlank() }
            val isLiveAny = apiKeyState.isLiveMode || hasAppsScript

            item {
                LibraryHeroCard(
                    folderCount = folders.size,
                    driveCount = driveLabels.size,
                    mediaCount = mediaCount,
                    fileCount = fileCount,
                    hasWriteToken = hasWriteAny,
                    isLiveMode = isLiveAny
                )
            }

            if (!isLiveAny) {
                item {
                    PreviewModeNoticeCard(onConfigureClick = onOpenSettings)
                }
            }

            if (driveLabels.size > 1) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedDriveLabel == null,
                            onClick = { onSelectDriveLabel(null) },
                            label = { Text("All Drives") },
                            modifier = Modifier.testTag("drive_filter_all")
                        )
                        driveLabels.forEach { label ->
                            FilterChip(
                                selected = selectedDriveLabel == label,
                                onClick = { onSelectDriveLabel(label) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("drive_filter_$label")
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.section_linked_folders),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${folders.size} linked",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (folders.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.CreateNewFolder,
                        title = stringResource(R.string.empty_folders_title),
                        body = stringResource(R.string.empty_folders_body),
                        actionLabel = stringResource(R.string.action_add),
                        onAction = onAddFolderClick
                    )
                }
            } else {
                items(folders, key = { it.folderId }) { folder ->
                    FolderCard(
                        folder = folder,
                        previewItems = thumbnailsMap[folder.folderId].orEmpty(),
                        onClick = { onOpenFolder(folder) },
                        onEdit = { onRenameFolder(folder) },
                        onRefresh = { onRefreshFolder(folder) },
                        onOpenExternally = { onOpenFolderExternally(folder) },
                        onCopyLink = { onCopyFolderLink(folder) },
                        onRemove = { onRemoveFolder(folder) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryHeroCard(
    folderCount: Int,
    driveCount: Int,
    mediaCount: Int,
    fileCount: Int,
    hasWriteToken: Boolean,
    isLiveMode: Boolean
) {
    val badgeText = when {
        hasWriteToken -> "READ & WRITE • MULTI-DRIVE"
        isLiveMode -> "READ LIVE • SET TOKEN TO EDIT"
        else -> "READ/WRITE PREVIEW • MULTI-DRIVE"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(MineralTealDark, MineralTeal, Color(0xFF21627F))
                )
            )
            .padding(20.dp)
    ) {
        Column {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = GlacierAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Unified Multi-Drive Hub",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Organize, edit, upload, and browse links from different Google Drives",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f)
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                HeroStat(value = driveCount.toString(), label = "Drives")
                HeroStat(value = folderCount.toString(), label = stringResource(R.string.stat_folders))
                HeroStat(value = mediaCount.toString(), label = stringResource(R.string.stat_media))
                HeroStat(value = fileCount.toString(), label = stringResource(R.string.stat_files))
            }
        }
    }
}

@Composable
private fun HeroStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.76f)
        )
    }
}

@Composable
private fun PreviewModeNoticeCard(onConfigureClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Connect API Key or OAuth Token",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Preview folders support full local create/upload/rename/delete right now. Add an OAuth token in Settings for live Drive edits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
            }
            TextButton(
                onClick = onConfigureClick,
                modifier = Modifier.testTag("banner_configure_key_button")
            ) {
                Text(
                    text = "Keys",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun FolderCard(
    folder: FolderEntity,
    previewItems: List<DriveItemEntity>,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onRefresh: () -> Unit,
    onOpenExternally: () -> Unit,
    onCopyLink: () -> Unit,
    onRemove: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val hasError = folder.syncStatus == FolderSyncStatus.ERROR_401 ||
        folder.syncStatus == FolderSyncStatus.ERROR_403 ||
        folder.syncStatus == FolderSyncStatus.ERROR_404 ||
        folder.syncStatus == FolderSyncStatus.ERROR_GENERIC
    val accessLabel = when (folder.accessMode) {
        FolderAccessMode.APPS_SCRIPT -> "Apps Script"
        FolderAccessMode.SHARED_DRIVE -> "Shared Drive"
        FolderAccessMode.EDITOR_LINK -> "Full Edit"
        else -> "Read Only"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("folder_card_${folder.folderId}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (previewItems.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    previewItems.take(3).forEachIndexed { idx, media ->
                        val weight = if (previewItems.size >= 2 && idx == 0) 1.45f else 1f
                        DriveThumbnail(
                            item = media,
                            modifier = Modifier
                                .weight(weight)
                                .fillMaxHeight()
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (previewItems.isEmpty()) {
                    MimeIconBadge(
                        mimeType = "application/vnd.google-apps.folder",
                        fileName = folder.customName,
                        size = 44.dp
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = folder.customName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        FolderStatusBadge(
                            syncStatus = folder.syncStatus,
                            isSample = folder.isSample
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = folder.driveLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = accessLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (!folder.oauthTokenOverride.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = "Custom drive token configured",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    val sizeText = if (folder.totalSizeBytes > 0L) {
                        DriveFormatters.formatBytes(folder.totalSizeBytes)
                    } else "—"
                    Text(
                        text = "${folder.itemCount} items  •  $sizeText",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("folder_menu_${folder.folderId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Folder options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit / Access Token") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_refresh)) },
                            leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onRefresh()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_open_in_drive)) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenExternally()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_copy_link)) },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onCopyLink()
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(R.string.action_remove),
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRemove()
                            }
                        )
                    }
                }
            }

            if (hasError && !folder.errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = folder.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderBrowserContent(
    browseState: FolderBrowseState,
    items: List<DriveItemEntity>,
    isRefreshing: Boolean,
    isUploading: Boolean,
    isLoadingMore: Boolean,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onBreadcrumbClick: (Int) -> Unit,
    onSubfolderClick: (DriveItemEntity) -> Unit,
    onMediaClick: (DriveItemEntity) -> Unit,
    onFileClick: (DriveItemEntity) -> Unit,
    onCreateSubfolderClick: () -> Unit,
    onUploadMediaClick: () -> Unit,
    onUploadFileClick: () -> Unit,
    onRenameItem: (DriveItemEntity) -> Unit,
    onDeleteItem: (DriveItemEntity) -> Unit,
    onLoadMore: () -> Unit,
    onOpenExternally: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canWriteUi = browseState.rootFolder.accessMode != FolderAccessMode.READ_ONLY

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("folder_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = browseState.breadcrumbs.last().label,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    browseState.breadcrumbs.forEachIndexed { index, crumb ->
                        val isLast = index == browseState.breadcrumbs.lastIndex
                        Text(
                            text = crumb.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isLast) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = !isLast) { onBreadcrumbClick(index) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                        if (!isLast) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            IconButton(onClick = onOpenExternally) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = stringResource(R.string.action_open_in_drive),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Write / Edit Action Toolbar inside folder browser
        if (canWriteUi) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCreateSubfolderClick,
                    enabled = !isUploading,
                    modifier = Modifier.testTag("folder_new_subfolder_button")
                ) {
                    Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Folder")
                }
                OutlinedButton(
                    onClick = onUploadMediaClick,
                    enabled = !isUploading,
                    modifier = Modifier.testTag("folder_upload_media_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Media")
                }
                OutlinedButton(
                    onClick = onUploadFileClick,
                    enabled = !isUploading,
                    modifier = Modifier.testTag("folder_upload_file_button")
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload File")
                }
                if (isUploading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!browseState.rootFolder.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = browseState.rootFolder.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                if (items.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.FolderOpen,
                            title = stringResource(R.string.empty_subfolder_title),
                            body = stringResource(R.string.empty_subfolder_body),
                            actionLabel = if (canWriteUi) "Upload File" else stringResource(R.string.action_refresh),
                            onAction = if (canWriteUi) onUploadFileClick else onRefresh
                        )
                    }
                } else {
                    items(items, key = { "${it.rootFolderId}:${it.itemId}" }) { item ->
                        FolderContentRow(
                            item = item,
                            canWriteUi = canWriteUi,
                            onClick = {
                                when {
                                    DriveFormatters.isFolder(item.mimeType) -> onSubfolderClick(item)
                                    DriveFormatters.isMedia(item.mimeType) -> onMediaClick(item)
                                    else -> onFileClick(item)
                                }
                            },
                            onRename = { onRenameItem(item) },
                            onDelete = { onDeleteItem(item) }
                        )
                    }
                }

                if (!browseState.rootFolder.nextPageToken.isNullOrBlank() &&
                    browseState.currentParentId == browseState.rootFolder.folderId
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedButton(
                                onClick = onLoadMore,
                                enabled = !isLoadingMore
                            ) {
                                if (isLoadingMore) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(stringResource(R.string.load_more))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderContentRow(
    item: DriveItemEntity,
    canWriteUi: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val isFolder = DriveFormatters.isFolder(item.mimeType)
    val isMedia = DriveFormatters.isMedia(item.mimeType)
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isMedia) {
                DriveThumbnail(
                    item = item,
                    showVideoBadge = true,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                MimeIconBadge(
                    mimeType = item.mimeType,
                    fileName = item.name,
                    size = 48.dp
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val meta = if (isFolder) {
                    "Folder  •  ${DriveFormatters.formatIsoDate(item.modifiedTime)}"
                } else {
                    "${DriveFormatters.shortMimeLabel(item.mimeType, item.name)}  •  ${DriveFormatters.formatBytes(item.sizeBytes)}  •  ${DriveFormatters.formatIsoDate(item.modifiedTime)}"
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (canWriteUi) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Item actions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Rename") },
                            leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}
