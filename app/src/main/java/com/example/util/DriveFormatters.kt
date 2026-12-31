package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

const val DRIVE_FOLDER_MIME = "application/vnd.google-apps.folder"

enum class FileCategory(val label: String) {
    ALL("All"),
    PDF("PDF"),
    DOCS("Docs"),
    SHEETS("Sheets"),
    ARCHIVES("Archives"),
    APK("APKs"),
    AUDIO("Audio"),
    OTHER("Other")
}

object DriveFormatters {
    private val sizeUnits = arrayOf("B", "KB", "MB", "GB", "TB")
    private val sizeFormat = DecimalFormat("0.#")

    fun formatBytes(bytes: Long?): String {
        if (bytes == null || bytes < 0L) return "—"
        if (bytes < 1024L) return "$bytes B"
        var value = bytes.toDouble()
        var unitIdx = 0
        while (value >= 1024.0 && unitIdx < sizeUnits.lastIndex) {
            value /= 1024.0
            unitIdx++
        }
        return "${sizeFormat.format(value)} ${sizeUnits[unitIdx]}"
    }

    fun formatIsoDate(isoString: String?): String {
        if (isoString.isNullOrBlank()) return "Unknown"
        val parsed = parseIsoTimestamp(isoString) ?: return isoString.take(10)
        val out = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return out.format(Date(parsed))
    }

    fun parseIsoTimestamp(isoString: String?): Long? {
        if (isoString.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd"
        )
        for (pattern in patterns) {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = runCatching { sdf.parse(isoString) }.getOrNull()
            if (date != null) return date.time
        }
        return null
    }

    fun isFolder(mimeType: String): Boolean = mimeType == DRIVE_FOLDER_MIME

    fun isImage(mimeType: String): Boolean = mimeType.startsWith("image/")

    fun isVideo(mimeType: String): Boolean = mimeType.startsWith("video/")

    fun isMedia(mimeType: String): Boolean = isImage(mimeType) || isVideo(mimeType)

    fun categorize(mimeType: String, fileName: String): FileCategory {
        val lowerMime = mimeType.lowercase(Locale.US)
        val lowerName = fileName.lowercase(Locale.US)
        return when {
            lowerMime == "application/pdf" || lowerName.endsWith(".pdf") -> FileCategory.PDF
            lowerMime.contains("document") ||
                lowerMime.contains("word") ||
                lowerMime == "text/plain" ||
                lowerMime == "text/markdown" ||
                lowerName.endsWith(".doc") ||
                lowerName.endsWith(".docx") ||
                lowerName.endsWith(".txt") ||
                lowerName.endsWith(".md") -> FileCategory.DOCS
            lowerMime.contains("spreadsheet") ||
                lowerMime.contains("excel") ||
                lowerMime.contains("csv") ||
                lowerMime.contains("presentation") ||
                lowerMime.contains("powerpoint") ||
                lowerName.endsWith(".xlsx") ||
                lowerName.endsWith(".csv") ||
                lowerName.endsWith(".pptx") -> FileCategory.SHEETS
            lowerMime.contains("zip") ||
                lowerMime.contains("tar") ||
                lowerMime.contains("rar") ||
                lowerMime.contains("7z") ||
                lowerMime.contains("gzip") ||
                lowerName.endsWith(".zip") ||
                lowerName.endsWith(".rar") ||
                lowerName.endsWith(".7z") -> FileCategory.ARCHIVES
            lowerMime == "application/vnd.android.package-archive" ||
                lowerName.endsWith(".apk") -> FileCategory.APK
            lowerMime.startsWith("audio/") ||
                lowerName.endsWith(".mp3") ||
                lowerName.endsWith(".wav") ||
                lowerName.endsWith(".m4a") ||
                lowerName.endsWith(".flac") -> FileCategory.AUDIO
            else -> FileCategory.OTHER
        }
    }

    fun shortMimeLabel(mimeType: String, fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").uppercase(Locale.US)
        return when {
            mimeType == DRIVE_FOLDER_MIME -> "FOLDER"
            mimeType == "application/vnd.google-apps.document" -> "GDOC"
            mimeType == "application/vnd.google-apps.spreadsheet" -> "GSHEET"
            mimeType == "application/vnd.google-apps.presentation" -> "GSLIDE"
            mimeType == "application/vnd.android.package-archive" -> "APK"
            ext.isNotBlank() && ext.length <= 5 -> ext
            mimeType.contains("/") -> mimeType.substringAfter('/').take(6).uppercase(Locale.US)
            else -> "FILE"
        }
    }
}
