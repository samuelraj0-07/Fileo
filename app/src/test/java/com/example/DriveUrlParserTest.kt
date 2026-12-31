package com.example

import com.example.util.DriveFormatters
import com.example.util.DriveUrlParseResult
import com.example.util.DriveUrlParser
import com.example.util.FileCategory
import com.example.util.InvalidReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveUrlParserTest {
    @Test
    fun parsesStandardFolderUrlWithQueryParams() {
        val result = DriveUrlParser.parseFolderUrl(
            "https://drive.google.com/drive/folders/1AbCdEfGhIjKlMnOpQrStUvWx?usp=sharing"
        )
        assertTrue(result is DriveUrlParseResult.Valid)
        val valid = result as DriveUrlParseResult.Valid
        assertEquals("1AbCdEfGhIjKlMnOpQrStUvWx", valid.folderId)
        assertEquals(
            "https://drive.google.com/drive/folders/1AbCdEfGhIjKlMnOpQrStUvWx",
            valid.normalizedUrl
        )
    }

    @Test
    fun parsesMultiAccountFolderUrl() {
        val result = DriveUrlParser.parseFolderUrl(
            "https://drive.google.com/drive/u/2/folders/1XyZ_9876543210-abcd"
        )
        assertTrue(result is DriveUrlParseResult.Valid)
        assertEquals("1XyZ_9876543210-abcd", (result as DriveUrlParseResult.Valid).folderId)
    }

    @Test
    fun parsesOpenIdUrl() {
        val result = DriveUrlParser.parseFolderUrl(
            "https://drive.google.com/open?id=1AbCdEfGhIjKlMnOpQrStUvWx"
        )
        assertTrue(result is DriveUrlParseResult.Valid)
        assertEquals("1AbCdEfGhIjKlMnOpQrStUvWx", (result as DriveUrlParseResult.Valid).folderId)
    }

    @Test
    fun parsesBareFolderId() {
        val result = DriveUrlParser.parseFolderUrl("1AbCdEfGhIjKlMnOpQrStUvWx")
        assertTrue(result is DriveUrlParseResult.Valid)
        assertEquals("1AbCdEfGhIjKlMnOpQrStUvWx", (result as DriveUrlParseResult.Valid).folderId)
    }

    @Test
    fun rejectsEmptyAndInvalidUrls() {
        val empty = DriveUrlParser.parseFolderUrl("   ")
        assertEquals(InvalidReason.EMPTY, (empty as DriveUrlParseResult.Invalid).reason)

        val wrongHost = DriveUrlParser.parseFolderUrl("https://example.com/drive/folders/1AbCdEfGhIjKlMnOp")
        assertEquals(InvalidReason.BAD_FORMAT, (wrongHost as DriveUrlParseResult.Invalid).reason)

        val missingId = DriveUrlParser.parseFolderUrl("https://drive.google.com/drive/my-drive")
        assertEquals(InvalidReason.BAD_FORMAT, (missingId as DriveUrlParseResult.Invalid).reason)
    }

    @Test
    fun formatsBytesAndCategorizesFiles() {
        assertEquals("—", DriveFormatters.formatBytes(null))
        assertEquals("512 B", DriveFormatters.formatBytes(512L))
        assertEquals("1.5 KB", DriveFormatters.formatBytes(1536L))
        assertEquals(FileCategory.PDF, DriveFormatters.categorize("application/pdf", "guide.pdf"))
        assertEquals(FileCategory.APK, DriveFormatters.categorize("application/vnd.android.package-archive", "app.apk"))
        assertEquals(FileCategory.AUDIO, DriveFormatters.categorize("audio/mpeg", "song.mp3"))
        assertEquals(FileCategory.ARCHIVES, DriveFormatters.categorize("application/zip", "pack.zip"))
    }

    @Test
    fun parsesAppsScriptWebAppUrl() {
        val url = "https://script.google.com/macros/s/AKfycbzXWWRjazRJQ51qM_BzJH5TqwimBc/exec"
        assertTrue(DriveUrlParser.isAppsScriptUrl(url))
        val result = DriveUrlParser.parseFolderUrl(url)
        assertTrue(result is DriveUrlParseResult.Valid)
        val valid = result as DriveUrlParseResult.Valid
        assertTrue(valid.isAppsScript)
        assertTrue(valid.folderId.startsWith("gas_"))
        assertEquals(url, valid.normalizedUrl)
    }
}
