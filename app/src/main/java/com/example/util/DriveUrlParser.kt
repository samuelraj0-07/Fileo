package com.example.util

import java.net.URI

sealed class DriveUrlParseResult {
    data class Valid(
        val folderId: String,
        val normalizedUrl: String,
        val isAppsScript: Boolean = false
    ) : DriveUrlParseResult()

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
    private val appsScriptDeployRegex = Regex("""/macros/(?:u/\d+/)?s/([a-zA-Z0-9_-]{15,})/(?:exec|dev)""")

    fun isAppsScriptUrl(rawInput: String): Boolean {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return false
        val candidate = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else "https://$trimmed"
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return false
        val host = uri.host?.lowercase().orEmpty()
        return host == "script.google.com" && appsScriptDeployRegex.containsMatchIn(uri.path.orEmpty())
    }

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
                    normalizedUrl = "https://drive.google.com/drive/folders/$trimmed",
                    isAppsScript = false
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

        // Support Google Apps Script Web App URLs (script.google.com/macros/s/<ID>/exec)
        if (host == "script.google.com") {
            val match = appsScriptDeployRegex.find(uri.path.orEmpty())
            val deployId = match?.groupValues?.get(1)
            return if (!deployId.isNullOrBlank()) {
                val stableId = "gas_${deployId.take(28)}"
                val endpoint = if (uri.path.orEmpty().endsWith("/dev")) "dev" else "exec"
                val cleanUrl = "https://script.google.com/macros/s/$deployId/$endpoint"
                DriveUrlParseResult.Valid(
                    folderId = stableId,
                    normalizedUrl = cleanUrl,
                    isAppsScript = true
                )
            } else {
                DriveUrlParseResult.Invalid(InvalidReason.BAD_FORMAT)
            }
        }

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
                normalizedUrl = "https://drive.google.com/drive/folders/$folderId",
                isAppsScript = false
            )
        } else {
            DriveUrlParseResult.Invalid(InvalidReason.BAD_FORMAT)
        }
    }
}
