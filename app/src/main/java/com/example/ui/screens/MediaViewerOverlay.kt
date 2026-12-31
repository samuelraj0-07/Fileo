package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DriveItemEntity
import com.example.ui.components.DriveThumbnail
import com.example.ui.components.InAppVideoPlayer
import com.example.util.DriveFormatters

@Composable
fun MediaViewerOverlay(
    mediaItems: List<DriveItemEntity>,
    startIndex: Int?,
    folderNameLookup: Map<String, String>,
    activeApiKey: String,
    onClose: () -> Unit,
    onShowDetails: (DriveItemEntity) -> Unit,
    onOpenExternally: (DriveItemEntity) -> Unit,
    onDownload: (DriveItemEntity) -> Unit
) {
    if (startIndex == null || mediaItems.isEmpty()) return

    val safeStart = startIndex.coerceIn(0, mediaItems.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { mediaItems.size })
    var chromeVisible by remember { mutableStateOf(true) }
    var currentPageZoomed by remember { mutableStateOf(false) }
    var activeVideoKey by remember { mutableStateOf<String?>(null) }

    val currentItem = mediaItems.getOrNull(pagerState.currentPage) ?: mediaItems.first()
    val currentItemKey = "${currentItem.rootFolderId}:${currentItem.itemId}"
    val isCurrentVideoPlaying = activeVideoKey == currentItemKey && DriveFormatters.isVideo(currentItem.mimeType)
    val sourceFolder = folderNameLookup[currentItem.rootFolderId] ?: "Shared Folder"

    // Reset active video when user swipes to another page
    LaunchedEffect(currentItemKey) {
        if (activeVideoKey != null && activeVideoKey != currentItemKey) {
            activeVideoKey = null
        }
    }

    BackHandler(enabled = true) {
        if (isCurrentVideoPlaying) {
            activeVideoKey = null
            chromeVisible = true
        } else {
            onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("media_viewer_overlay")
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !currentPageZoomed,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val item = mediaItems[page]
            val itemKey = "${item.rootFolderId}:${item.itemId}"
            val isActivePage = page == pagerState.currentPage
            val isPlayingHere = isActivePage && activeVideoKey == itemKey && DriveFormatters.isVideo(item.mimeType)

            if (isPlayingHere) {
                InAppVideoPlayer(
                    item = item,
                    activeApiKey = activeApiKey,
                    isActivePage = isActivePage,
                    onOpenExternally = { onOpenExternally(item) },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ZoomableMediaPage(
                    item = item,
                    isActivePage = isActivePage,
                    onTap = { chromeVisible = !chromeVisible },
                    onZoomChanged = { zoomed ->
                        if (isActivePage) currentPageZoomed = zoomed
                    },
                    onPlayVideo = {
                        currentPageZoomed = false
                        activeVideoKey = itemKey
                        chromeVisible = true
                    }
                )
            }
        }

        // Top Bar Overlay
        AnimatedVisibility(
            visible = chromeVisible || isCurrentVideoPlaying,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("viewer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_viewer),
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentItem.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${pagerState.currentPage + 1} / ${mediaItems.size}  •  $sourceFolder",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isCurrentVideoPlaying) {
                        IconButton(
                            onClick = { onOpenExternally(currentItem) },
                            modifier = Modifier.testTag("viewer_video_top_open_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = stringResource(R.string.cd_open_browser),
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = { onDownload(currentItem) },
                            modifier = Modifier.testTag("viewer_video_top_download_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.cd_download_file),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Bottom Action Bar Overlay (hidden during active video playback so ExoPlayer seek bar has unobstructed space)
        AnimatedVisibility(
            visible = chromeVisible && !isCurrentVideoPlaying,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DriveFormatters.formatBytes(currentItem.sizeBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Text(
                            text = DriveFormatters.formatIsoDate(currentItem.modifiedTime),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onShowDetails(currentItem) },
                            modifier = Modifier.testTag("viewer_details_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.cd_media_details),
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = { onOpenExternally(currentItem) },
                            modifier = Modifier.testTag("viewer_open_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = stringResource(R.string.cd_open_browser),
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = { onDownload(currentItem) },
                            modifier = Modifier.testTag("viewer_download_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.cd_download_file),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableMediaPage(
    item: DriveItemEntity,
    isActivePage: Boolean,
    onTap: () -> Unit,
    onZoomChanged: (Boolean) -> Unit,
    onPlayVideo: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val isVideo = DriveFormatters.isVideo(item.mimeType)

    // Reset zoom when swiped away
    LaunchedEffect(isActivePage) {
        if (!isActivePage) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1.05f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.rootFolderId, item.itemId) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        if (isVideo) return@detectTapGestures
                        if (scale > 1.1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(item.rootFolderId, item.itemId, isVideo) {
                if (isVideo) return@pointerInput
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                    if (newScale > 1.02f) {
                        scale = newScale
                        val maxOffset = (newScale - 1f) * 500f
                        offset = Offset(
                            x = (offset.x + pan.x).coerceIn(-maxOffset, maxOffset),
                            y = (offset.y + pan.y).coerceIn(-maxOffset, maxOffset)
                        )
                    } else {
                        scale = 1f
                        offset = Offset.Zero
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        DriveThumbnail(
            item = item,
            contentScale = ContentScale.Fit,
            showVideoBadge = false,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
        )

        if (isVideo) {
            Surface(
                onClick = onPlayVideo,
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.testTag("viewer_video_play_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.action_play_video),
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (!item.videoDurationLabel.isNullOrBlank()) {
                            "Play (${item.videoDurationLabel})"
                        } else {
                            stringResource(R.string.action_play_video)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}
