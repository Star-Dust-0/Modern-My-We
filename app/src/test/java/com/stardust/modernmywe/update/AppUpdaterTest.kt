package com.stardust.modernmywe.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Version ordering and the release document: the two parts of the updater that need no network. */
class AppUpdaterTest {

    private fun release(tag: String, assets: String, body: String = "notes") = """
        {
          "tag_name": "$tag",
          "body": "$body",
          "html_url": "https://github.com/Star-Dust-0/Modern-My-We/releases/tag/$tag",
          "assets": [ $assets ]
        }
    """.trimIndent()

    private fun asset(name: String, url: String, size: Long = 2_900_000L) =
        """{"name":"$name","browser_download_url":"$url","size":$size}"""

    private val goodUrl = AppUpdater.ALLOWED_APK_PREFIX + "v1.3.0/MyWE-1.3.0.apk"

    @Test
    fun newerVersionsSortAboveOlderOnes() {
        assertEquals(1, AppUpdater.compareVersions("1.3.0", "1.2.0"))
        assertEquals(1, AppUpdater.compareVersions("1.10.0", "1.2.0"))
        assertEquals(-1, AppUpdater.compareVersions("1.2.0", "1.3.0"))
        assertEquals(0, AppUpdater.compareVersions("v1.2.0", "1.2.0"))
        assertEquals(0, AppUpdater.compareVersions("V1.2", "1.2.0"))
        assertEquals(1, AppUpdater.compareVersions("1.2.1", "1.2"))
        assertEquals(0, AppUpdater.compareVersions("v1.3.0-beta", "1.3.0"))
    }

    @Test
    fun aReleaseWithASignedApkIsRead() {
        val info = AppUpdater.parseRelease(release("v1.3.0", asset("MyWE-1.3.0.apk", goodUrl)))
        assertNotNull(info)
        assertEquals("1.3.0", info!!.latestVersion)
        assertEquals("MyWE-1.3.0.apk", info.apkName)
        assertEquals(goodUrl, info.apkUrl)
        assertEquals(2_900_000L, info.apkSizeBytes)
        assertEquals("notes", info.releaseNotes)
        assertEquals("https://github.com/Star-Dust-0/Modern-My-We/releases/tag/v1.3.0", info.releasePageUrl)
    }

    @Test
    fun aDebugApkIsNeverTheUpdate() {
        val assets = asset("MyWE-1.3.0-debug.apk", goodUrl) + "," + asset("MyWE-1.3.0.apk", goodUrl)
        val info = AppUpdater.parseRelease(release("v1.3.0", assets))
        assertEquals("MyWE-1.3.0.apk", info!!.apkName)
    }

    @Test
    fun anApkFromAnywhereElseIsRefused() {
        assertNull(AppUpdater.parseRelease(release("v1.3.0", asset("MyWE-1.3.0.apk", "https://example.com/evil.apk"))))
        val lookAlike = asset("MyWE-1.3.0.apk", "https://github.com/Someone-Else/Modern-My-We/releases/download/v1.3.0/x.apk")
        assertNull(AppUpdater.parseRelease(release("v1.3.0", lookAlike)))
        val otherRepo = asset("x.apk", "https://github.com/Star-Dust-0/Other-App/releases/download/v1.3.0/x.apk")
        assertNull(AppUpdater.parseRelease(release("v1.3.0", otherRepo)))
    }

    @Test
    fun aReleaseWithoutAnApkIsNotAnUpdate() {
        assertNull(AppUpdater.parseRelease(release("v1.3.0", asset("source.zip", goodUrl))))
        assertNull(AppUpdater.parseRelease(release("v1.3.0", "")))
        assertNull(AppUpdater.parseRelease("not json"))
    }
}
