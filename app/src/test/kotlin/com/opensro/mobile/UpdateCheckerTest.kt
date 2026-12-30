package com.opensro.mobile

import com.opensro.mobile.update.UpdateChecker
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdateCheckerTest {
    @Test
    fun comparesVersionsNumerically() {
        assertTrue(UpdateChecker.isNewer("2.11.0", "2.10.7"))
        assertTrue(UpdateChecker.isNewer("2.10.10", "2.10.9"))
        assertFalse(UpdateChecker.isNewer("2.10.7", "2.10.7"))
        assertFalse(UpdateChecker.isNewer("2.9.9", "2.10.0"))
        assertEquals(0, UpdateChecker.compareVersions("2.10", "2.10.0"))
    }

    @Test
    fun picksNewerReleaseWithApkAsset() {
        val json =
            """{"tag_name":"v2.11.0","body":"Notes","html_url":"https://github.com/Zeidev/opensro-mobile/releases/tag/v2.11.0","assets":[{"name":"app-release.apk","browser_download_url":"https://example.com/app-release.apk","size":123}]}"""
        val info = UpdateChecker.parseRelease(json, "2.10.7")
        assertEquals("2.11.0", info?.version)
        assertEquals("https://example.com/app-release.apk", info?.apkUrl)
        assertNull(UpdateChecker.parseRelease(json, "2.11.0"))
        assertNull(UpdateChecker.parseRelease("""{"tag_name":"v2.11.0","assets":[]}""", "2.10.7"))
        assertEquals("2.11.0", UpdateChecker.versionFromTag("v2.11.0"))
        val hashed =
            """{"tag_name":"v2.11.0","body":"Notes\nSHA256: AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA","assets":[{"name":"app-release.apk","browser_download_url":"https://example.com/app-release.apk","size":123}]}"""
        assertEquals("a".repeat(64), UpdateChecker.parseRelease(hashed, "2.10.7")?.digest)
    }

    @Test
    fun releasePublishedAfterInstallIsAnUpdateEvenWithANewVersionScheme() {
        val published = java.time.Instant.parse("2026-12-29T13:38:24Z").toEpochMilli()
        val json =
            """{"tag_name":"v1.0.1","published_at":"2026-12-29T13:38:24Z","body":"Notes","html_url":"https://github.com/Zeidev/opensro-mobile/releases/tag/v1.0.1","assets":[{"name":"app-release.apk","browser_download_url":"https://example.com/app-release.apk","size":123}]}"""
        val installedBefore = published - 3_600_000L
        val installedAfter = published + 3_600_000L
        assertEquals("1.0.1", UpdateChecker.parseRelease(json, "2.10.7", installedBefore)?.version)
        assertNull(UpdateChecker.parseRelease(json, "2.10.7", installedAfter))
        assertNull(UpdateChecker.parseRelease(json, "1.0.1", installedBefore))
    }
}
