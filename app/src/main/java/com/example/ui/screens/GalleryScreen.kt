package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DriveItemEntity
import com.example.data.local.FolderEntity
import com.example.ui.GalleryMediaFilter
import com.example.ui.GallerySortField
import com.example.ui.components.DriveThumbnail
import com.example.ui.components.EmptyStateView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    folders: List<FolderEntity>,
    mediaItems: List<DriveItemEntity>,
    selectedFolderId: String?,
    selectedMediaFilter: GalleryMediaFilter,
    sortField: GallerySortField,
    sortAscending: Boolean,
    isRefreshing: Boolean,
    onSelectFolder: (String?) -> Unit,
    onSelectMediaFilter: (GalleryMediaFilter) -> Unit,
    onSelectSort: (GallerySortField) -> Unit,
    onRefresh: () -> Unit,
    onMediaClick: (List<DriveItemEntity>, DriveItemEntity) -> Unit,
    onAddFolderClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Horizontal folder & media type filter chip row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedFolderId == null,
                onClick = { onSelectFolder(null) },
                label = { Text(stringResource(R.string.filter_all_folders)) },
                modifier = Modifier.testTag("gallery_filter_all")
            )
            folders.forEach { folder ->
                FilterChip(
                    selected = selectedFolderId == folder.folderId,
                    onClick = { onSelectFolder(folder.folderId) },
                    label = { Text(folder.customName, maxLines = 1) },
                    modifier = Modifier.testTag("gallery_filter_${folder.folderId}")
                )
            }
        }

        // Media type filter chips + item count
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = selectedMediaFilter == GalleryMediaFilter.ALL,
                onClick = { onSelectMediaFilter(GalleryMediaFilter.ALL) },
                label = { Text(stringResource(R.string.filter_all_media)) },
                modifier = Modifier.testTag("gallery_type_all")
            )
            FilterChip(
                selected = selectedMediaFilter == GalleryMediaFilter.PHOTOS,
                onClick = { onSelectMediaFilter(GalleryMediaFilter.PHOTOS) },
                label = { Text(stringResource(R.string.filter_photos)) },
                modifier = Modifier.testTag("gallery_type_photos")
            )
            FilterChip(
                selected = selectedMediaFilter == GalleryMediaFilter.VIDEOS,
                onClick = { onSelectMediaFilter(GalleryMediaFilter.VIDEOS) },
                label = { Text(stringResource(R.string.filter_videos)) },
                modifier = Modifier.testTag("gallery_type_videos")
            )
        }

        // Sort Row (matching FilesScreen visual language)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${mediaItems.size} items",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                GallerySortButton(
                    label = stringResource(R.string.sort_date),
                    active = sortField == GallerySortField.DATE_MODIFIED,
                    ascending = sortAscending,
                    testTag = "gallery_sort_date",
                    onClick = { onSelectSort(GallerySortField.DATE_MODIFIED) }
                )
                GallerySortButton(
                    label = stringResource(R.string.sort_name),
                    active = sortField == GallerySortField.NAME,
                    ascending = sortAscending,
                    testTag = "gallery_sort_name",
                    onClick = { onSelectSort(GallerySortField.NAME) }
                )
                GallerySortButton(
                    label = stringResource(R.string.sort_size),
                    active = sortField == GallerySortField.SIZE,
                    ascending = sortAscending,
                    testTag = "gallery_sort_size",
                    onClick = { onSelectSort(GallerySortField.SIZE) }
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (mediaItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val isFiltered = selectedFolderId != null || selectedMediaFilter != GalleryMediaFilter.ALL
                    EmptyStateView(
                        icon = Icons.Outlined.PhotoLibrary,
                        title = stringResource(R.string.empty_gallery_title),
                        body = if (isFiltered) {
                            "No matching items for the selected filters."
                        } else {
                            stringResource(R.string.empty_gallery_body)
                        },
                        actionLabel = if (isFiltered) {
                            "Reset Filters"
                        } else {
                            stringResource(R.string.action_add)
                        },
                        onAction = {
                            if (isFiltered) {
                                onSelectFolder(null)
                                onSelectMediaFilter(GalleryMediaFilter.ALL)
                            } else {
                                onAddFolderClick()
                            }
                        }
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("gallery_grid"),
                    contentPadding = PaddingValues(
                        start = 4.dp,
                        end = 4.dp,
                        top = 4.dp,
                        bottom = 96.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(mediaItems, key = { "${it.rootFolderId}:${it.itemId}" }) { item ->
                        DriveThumbnail(
                            item = item,
                            showVideoBadge = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .testTag("gallery_tile_${item.itemId}")
                                .clickable { onMediaClick(mediaItems, item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GallerySortButton(
    label: String,
    active: Boolean,
    ascending: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        if (active) {
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = if (ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                contentDescription = if (ascending) "Sorted ascending" else "Sorted descending",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
