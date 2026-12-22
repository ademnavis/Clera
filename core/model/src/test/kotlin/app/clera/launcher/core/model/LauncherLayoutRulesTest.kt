package app.clera.launcher.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherLayoutRulesTest {

    @Test
    fun clampDockCountRespectsBounds() {
        assertEquals(4, LauncherLayoutRules.clampDockCount(2))
        assertEquals(4, LauncherLayoutRules.clampDockCount(4))
        assertEquals(5, LauncherLayoutRules.clampDockCount(5))
        assertEquals(5, LauncherLayoutRules.clampDockCount(9))
    }

    @Test
    fun toggleDockKeyAddsRemovesAndEvictsOldestWhenFull() {
        val initial = listOf("a", "b", "c", "d")
        val added = LauncherLayoutRules.toggleDockKey(initial, "e", maxCount = 4)
        assertEquals(listOf("b", "c", "d", "e"), added)

        val removed = LauncherLayoutRules.toggleDockKey(added, "c", maxCount = 4)
        assertEquals(listOf("b", "d", "e"), removed)

        val fiveSlot = LauncherLayoutRules.toggleDockKey(initial, "e", maxCount = 5)
        assertEquals(listOf("a", "b", "c", "d", "e"), fiveSlot)
    }

    @Test
    fun groupAlphabeticallyPlacesSymbolsLastAndSortsLabels() {
        val apps = listOf(
            AppInfo("p3", "A", "Zoom"),
            AppInfo("p1", "A", "1Password"),
            AppInfo("p2", "A", "alpha"),
            AppInfo("p4", "A", "Atlas"),
        )
        val sections = LauncherLayoutRules.groupAlphabetically(apps)
        assertEquals(listOf('A', 'Z', '#'), sections.map { it.letter })
        assertEquals(listOf("alpha", "Atlas"), sections.first().apps.map { it.label })
    }
}
