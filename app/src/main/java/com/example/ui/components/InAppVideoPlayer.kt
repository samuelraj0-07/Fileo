package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.DriveItemEntity

internal fun buildVideoStreamCandidates(
    item: DriveItemEntity,
    activeApiKey: String
): List<String> = buildList {
    item.localContentUri?.takeIf { it.isNotBlank() }?.let { add(it) }
    if (!item.isSample && item.itemId.isNotBlank()) {
        // drive.usercontent.google.com avoids Drive's HTML virus-scan warning page for larger videos.
        add("https://drive.usercontent.google.com/download?id=${item.itemId}&export=download&confirm=t")
        add("https://drive.google.com/uc?export=download&confirm=t&id=${item.itemId}")
        item.webContentLink?.takeIf { it.isNotBlank() }?.let { add(it) }
        if (activeApiKey.isNotBlank()) {
            add("https://www.googleapis.com/drive/v3/files/${item.itemId}?alt=media&key=$activeApiKey")
        }
    }
}.distinct()

@OptIn(UnstableApi::class)
@Composable
fun InAppVideoPlayer(
    item: DriveItemEntity,
    activeApiKey: String,
    isActivePage: Boolean,
    onOpenExternally: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val candidates = remember(item.rootFolderId, item.itemId, item.localContentUri, item.webContentLink, activeApiKey) {
        buildVideoStreamCandidates(item, activeApiKey)
    }

    var candidateIndex by remember(candidates) { mutableIntStateOf(0) }
    var retryNonce by remember(candidates) { mutableIntStateOf(0) }
    var isBuffering by remember(candidates) { mutableStateOf(true) }
    var allFailed by remember(candidates) { mutableStateOf(candidates.isEmpty()) }

    val exoPlayer = remember(context) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setUserAgent("DriveFolio/1.0 (Android)")
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
            .apply {
                playWhenReady = true
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    allFailed = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val nextIndex = candidateIndex + 1
                if (nextIndex < candidates.size) {
                    candidateIndex = nextIndex
                } else {
                    isBuffering = false
                    allFailed = true
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(isActivePage, exoPlayer) {
        if (!isActivePage) {
            exoPlayer.pause()
        }
    }

    LaunchedEffect(candidates, candidateIndex, retryNonce) {
        val url = candidates.getOrNull(candidateIndex)
        if (url == null) {
            isBuffering = false
            allFailed = true
            return@LaunchedEffect
        }
        isBuffering = true
        allFailed = false
        exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(url)))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = isActivePage
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("in_app_video_player"),
        contentAlignment = Alignment.Center
    ) {
        if (!allFailed) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        controllerAutoShow = true
                        controllerShowTimeoutMs = 3_000
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        layoutParams = FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isBuffering && !allFailed) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(44.dp)
            )
        }

        if (allFailed) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.85f),
                modifier = Modifier.padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(
                            if (item.isSample) R.string.video_sample_notice else R.string.video_error_fallback
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                    if (!item.isSample) {
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = {
                                    candidateIndex = 0
                                    retryNonce++
                                },
                                modifier = Modifier.testTag("video_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(stringResource(R.string.action_retry))
                            }
                            Button(
                                onClick = onOpenExternally,
                                modifier = Modifier.testTag("video_open_external_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(stringResource(R.string.action_open))
                            }
                        }
                    }
                }
            }
        }
    }
}
