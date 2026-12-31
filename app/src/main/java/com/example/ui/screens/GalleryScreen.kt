package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DriveItemEntity
import com.example.data.local.FolderEntity
import com.example.ui.components.DriveThumbnail
import com.example.ui.components.EmptyStateView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    folders: List<FolderEntity>,
    mediaItems: List<DriveItemEntity>,
    selectedFolderId: String?,
    isRefreshing: Boolean,
    onSelectFolder: (String?) -> Unit,
    onRefresh: () -> Unit,
    onMediaClick: (List<DriveItemEntity>, DriveItemEntity) -> Unit,
    onAddFolderClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Horizontal filter chip row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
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

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (mediaItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize()) {
                    EmptyStateView(
                        icon = Icons.Outlined.PhotoLibrary,
                        title = stringResource(R.string.empty_gallery_title),
                        body = stringResource(R.string.empty_gallery_body),
                        actionLabel = stringResource(R.string.action_add),
                        onAction = onAddFolderClick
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
                    items(mediaItems, key = { it.itemId }) { item ->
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
