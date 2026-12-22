package app.clera.launcher.core.common

import app.clera.launcher.core.model.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchEngineTest {

    private val sampleApps = listOf(
        AppInfo("com.android.camera", "CameraActivity", "Camera"),
        AppInfo("com.google.android.gm", "GmailActivity", "Gmail"),
        AppInfo("com.android.vending", "PlayActivity", "Play Store"),
        AppInfo("com.spotify.music", "MainActivity", "Spotify"),
        AppInfo("com.android.settings", "SettingsActivity", "Settings"),
        AppInfo("org.mozilla.firefox", "BrowserActivity", "Firefox Browser"),
        AppInfo("app.secret.vault", "VaultActivity", "Secret Vault"),
    )

    @Test
    fun emptyQuery_returnsAlphabeticalVisibleApps() {
        val result = AppSearchEngine.search(
            apps = sampleApps,
            rawQuery = "",
            hiddenComponentKeys = setOf("0:app.secret.vault/VaultActivity"),
        )
        assertEquals(6, result.size)
        assertEquals("Camera", result.first().label)
        assertEquals("Spotify", result.last().label)
    }

    @Test
    fun exactAndPrefixMatchesRankFirst() {
        val result = AppSearchEngine.search(sampleApps, "cam")
        assertEquals(listOf("Camera"), result.map { it.label })
    }

    @Test
    fun acronymMatchesMultiWordLabels() {
        val result = AppSearchEngine.search(sampleApps, "ps")
        assertTrue(result.any { it.label == "Play Store" })
        assertEquals("Play Store", result.first().label)
    }

    @Test
    fun wordBoundaryMatchesSecondWord() {
        val result = AppSearchEngine.search(sampleApps, "brow")
        assertEquals("Firefox Browser", result.first().label)
    }

    @Test
    fun packageNameMatchFindsApp() {
        val result = AppSearchEngine.search(sampleApps, "mozilla")
        assertEquals("Firefox Browser", result.first().label)
    }

    @Test
    fun hiddenAppIsExcludedUnlessIncludeHiddenIsTrue() {
        val hiddenKey = "0:app.secret.vault/VaultActivity"
        val hiddenExcluded = AppSearchEngine.search(sampleApps, "vault", setOf(hiddenKey), includeHidden = false)
        assertTrue(hiddenExcluded.isEmpty())

        val hiddenIncluded = AppSearchEngine.search(sampleApps, "vault", setOf(hiddenKey), includeHidden = true)
        assertEquals(listOf("Secret Vault"), hiddenIncluded.map { it.label })
    }
}
