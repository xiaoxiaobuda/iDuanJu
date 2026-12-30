package app.iduanju.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppReleaseCustomVersionTest {
    @Test fun parsesCustomBuildVersions() {
        assertEquals(listOf(1, 0, 39, 5), AppRelease.parseVersion("v1.0.39-custom.5-android"))
        assertEquals(listOf(1, 0, 39, 5), AppRelease.parseVersion("1.0.39-custom.5"))
        assertEquals(listOf(1, 0, 39), AppRelease.parseVersion("1.0.39-android"))
        assertNull(AppRelease.parseVersion("custom-1"))
    }

    @Test fun customBuildsSortAboveBaseAndBelowNextUpstream() {
        val base = AppRelease.parseVersion("1.0.39-android")!!
        val custom5 = AppRelease.parseVersion("v1.0.39-custom.5-android")!!
        val custom6 = AppRelease.parseVersion("v1.0.39-custom.6-android")!!
        val next = AppRelease.parseVersion("v1.0.40-android")!!
        assertTrue(AppRelease.compare(custom5, base) > 0)
        assertTrue(AppRelease.compare(custom6, custom5) > 0)
        assertTrue(AppRelease.compare(next, custom6) > 0)
    }

    @Test fun versionNameKeepsCustomSuffix() {
        val r = AppRelease(
            tag = "v1.0.39-custom.5-android",
            version = listOf(1, 0, 39, 5),
            name = "n",
            notes = "",
            apkUrl = "https://example.com/a.apk",
            apkName = "a.apk",
            apkSize = 1,
            sha256 = null,
            htmlUrl = "https://example.com",
        )
        assertEquals("1.0.39-custom.5", r.versionName)
    }
}
