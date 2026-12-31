package com.example.util

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import com.example.R
import com.example.data.local.DriveItemEntity

object ExternalFileActions {
    fun resolveDrawableResId(context: Context, drawableName: String?): Int? {
        if (drawableName.isNullOrBlank()) return null
        val id = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
        return id.takeIf { it != 0 }
    }

    fun openInBrowser(context: Context, url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun enqueueDownload(context: Context, item: DriveItemEntity, activeApiKey: String): DownloadOutcome {
        if (item.isSample) {
            return DownloadOutcome.SamplePreview
        }
        val url = when {
            !item.webContentLink.isNullOrBlank() -> item.webContentLink
            activeApiKey.isNotBlank() && !item.mimeType.startsWith("application/vnd.google-apps.") ->
                "https://www.googleapis.com/drive/v3/files/${item.itemId}?alt=media&key=$activeApiKey"
            !item.webViewLink.isNullOrBlank() -> {
                openInBrowser(context, item.webViewLink)
                return DownloadOutcome.OpenedInBrowser
            }
            else -> return DownloadOutcome.Failed
        }

        return runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(item.name)
                .setDescription(context.getString(R.string.app_name))
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, item.name)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
            dm.enqueue(request)
            DownloadOutcome.Started
        }.getOrElse {
            DownloadOutcome.Failed
        }
    }
}

sealed class DownloadOutcome {
    data object Started : DownloadOutcome()
    data object OpenedInBrowser : DownloadOutcome()
    data object SamplePreview : DownloadOutcome()
    data object Failed : DownloadOutcome()
}
