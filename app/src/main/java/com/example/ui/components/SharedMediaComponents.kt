package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.DriveItemEntity
import com.example.data.local.FolderSyncStatus
import com.example.ui.theme.ApkTint
import com.example.ui.theme.ArchiveTint
import com.example.ui.theme.AudioTint
import com.example.ui.theme.DocTint
import com.example.ui.theme.PdfTint
import com.example.ui.theme.SheetTint
import com.example.util.DriveFormatters
import com.example.util.ExternalFileActions
import com.example.util.FileCategory

data class MimeVisual(
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun rememberMimeVisual(mimeType: String, fileName: String): MimeVisual {
    val primary = MaterialTheme.colorScheme.primary
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    return remember(mimeType, fileName, primary, onSurfaceVariant) {
        when {
            DriveFormatters.isFolder(mimeType) -> MimeVisual(Icons.Outlined.Folder, primary)
            DriveFormatters.isImage(mimeType) -> MimeVisual(Icons.Outlined.Image, primary)
            DriveFormatters.isVideo(mimeType) -> MimeVisual(Icons.Outlined.VideoFile, ArchiveTint)
            else -> when (DriveFormatters.categorize(mimeType, fileName)) {
                FileCategory.PDF -> MimeVisual(Icons.Outlined.PictureAsPdf, PdfTint)
                FileCategory.DOCS -> MimeVisual(Icons.Outlined.Description, DocTint)
                FileCategory.SHEETS -> MimeVisual(Icons.Outlined.TableChart, SheetTint)
                FileCategory.ARCHIVES -> MimeVisual(Icons.Outlined.FolderZip, ArchiveTint)
                FileCategory.APK -> MimeVisual(Icons.Outlined.Android, ApkTint)
                FileCategory.AUDIO -> MimeVisual(Icons.Outlined.AudioFile, AudioTint)
                FileCategory.OTHER, FileCategory.ALL -> MimeVisual(Icons.Outlined.InsertDriveFile, onSurfaceVariant)
            }
        }
    }
}

@Composable
fun MimeIconBadge(
    mimeType: String,
    fileName: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val visual = rememberMimeVisual(mimeType, fileName)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(visual.tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = visual.icon,
            contentDescription = null,
            tint = visual.tint,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun DriveThumbnail(
    item: DriveItemEntity,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    showVideoBadge: Boolean = true
) {
    val context = LocalContext.current
    val localResId = remember(item.localDrawableName) {
        ExternalFileActions.resolveDrawableResId(context, item.localDrawableName)
    }
    val model: Any? = localResId
        ?: item.localContentUri?.takeIf { it.isNotBlank() }?.let { android.net.Uri.parse(it) }
        ?: item.thumbnailLink?.takeIf { it.isNotBlank() }
    val previewPainter = if (LocalInspectionMode.current && localResId != null) {
        painterResource(localResId)
    } else null
    val visual = rememberMimeVisual(item.mimeType, item.name)
    val isVideo = DriveFormatters.isVideo(item.mimeType)

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = item.name,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = visual.icon,
                contentDescription = item.name,
                tint = visual.tint.copy(alpha = 0.7f),
                modifier = Modifier.size(28.dp)
            )
        }

        if (isVideo && showVideoBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Video",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    if (!item.videoDurationLabel.isNullOrBlank()) {
                        Text(
                            text = item.videoDurationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FolderStatusBadge(
    syncStatus: String,
    isSample: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val (label, container, content, icon) = when {
        syncStatus == FolderSyncStatus.ERROR_401 -> Quad(
            "Auth (401)",
            colors.errorContainer,
            colors.onErrorContainer,
            Icons.Rounded.Lock
        )
        syncStatus == FolderSyncStatus.ERROR_403 -> Quad(
            "Private (403)",
            colors.errorContainer,
            colors.onErrorContainer,
            Icons.Rounded.Lock
        )
        syncStatus == FolderSyncStatus.ERROR_404 -> Quad(
            "Not Found",
            colors.errorContainer,
            colors.onErrorContainer,
            Icons.Rounded.ErrorOutline
        )
        syncStatus == FolderSyncStatus.ERROR_GENERIC -> Quad(
            "Sync Error",
            colors.errorContainer,
            colors.onErrorContainer,
            Icons.Rounded.ErrorOutline
        )
        isSample || syncStatus == FolderSyncStatus.PREVIEW -> Quad(
            if (isSample) "Sample" else "Preview",
            colors.secondaryContainer,
            colors.onSecondaryContainer,
            Icons.Rounded.Visibility
        )
        else -> Quad(
            "Synced",
            colors.tertiaryContainer,
            colors.onTertiaryContainer,
            Icons.Rounded.CheckCircle
        )
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = content
            )
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
