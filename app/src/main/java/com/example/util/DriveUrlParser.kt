package com.example.util

import java.net.URI

sealed class DriveUrlParseResult {
    data class Valid(val folderId: String, val normalizedUrl: String) : DriveUrlParseResult()
    data class Invalid(val reason: InvalidReason) : DriveUrlParseResult()
}

enum class InvalidReason {
    EMPTY,
    BAD_FORMAT
}

object DriveUrlParser {
    private val folderPathRegex = Regex("""/folders/([a-zA-Z0-9_-]{10,})""")
    private val queryIdRegex = Regex("""[?&]id=([a-zA-Z0-9_-]{10,})""")
    private val validIdChars = Regex("""^[a-zA-Z0-9_-]{10,120}$""")

    fun parseFolderUrl(rawInput: String): DriveUrlParseResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return DriveUrlParseResult.Invalid(InvalidReason.EMPTY)
        }

        // Allow pasting a bare Drive folder ID directly as well
        if (!trimmed.contains("/") && !trimmed.contains("?") && !trimmed.contains(".")) {
            return if (validIdChars.matches(trimmed)) {
                DriveUrlParseResult.Valid(
                    folderId = trimmed,
                    normalizedUrl = "https://drive.google.com/drive/folders/$trimmed"
                )
            } else {
                DriveUrlParseResult.Invalid(InvalidReason.BAD_FORMAT)
            }
        }

        val candidate = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }

        val uri = runCatching { URI(candidate) }.getOrNull()
            ?: return DriveUrlParseResult.Invalid(InvalidReason.BAD_FORMAT)

        val host = uri.host?.lowercase().orEmpty()
        val isGoogleDriveHost = host == "drive.google.com" ||
            host == "www.drive.google.com" ||
            host.endsWith(".drive.google.com")
        if (!isGoogleDriveHost) {
            return DriveUrlParseResult.Invalid(InvalidReason.BAD_FORMAT)
        }

        val pathMatch = folderPathRegex.find(uri.path.orEmpty())
        val folderId = pathMatch?.groupValues?.get(1)
            ?: queryIdRegex.find("?${uri.query.orEmpty()}")?.groupValues?.get(1)

        return if (!folderId.isNullOrBlank() && validIdChars.matches(folderId)) {
            DriveUrlParseResult.Valid(
                folderId = folderId,
                normalizedUrl = "https://drive.google.com/drive/folders/$folderId"
            )
        } else {
            DriveUrlParseResult.Invalid(InvalidReason.BAD_FORMAT)
        }
    }
}
