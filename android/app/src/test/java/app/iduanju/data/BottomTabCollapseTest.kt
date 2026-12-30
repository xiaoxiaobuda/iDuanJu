package app.iduanju.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BottomTabCollapseTest {
    @Test
    fun collapsedIndicesKeepsFourSlotsAndTracksSelection() {
        assertEquals(listOf(0, 1, 2), BottomTabPrefs.collapsedIndices(count = 3, selected = 1))
        assertEquals(listOf(0, 1, 2, 3), BottomTabPrefs.collapsedIndices(count = 4, selected = 3))
        // 超过 4 个：折叠为前 3 个 + 第 4 个
        assertEquals(listOf(0, 1, 2, 3), BottomTabPrefs.collapsedIndices(count = 7, selected = 1))
        // 选中项在第 4 个之后时，第 4 个槽位让给当前选中项
        assertEquals(listOf(0, 1, 2, 5), BottomTabPrefs.collapsedIndices(count = 7, selected = 5))
    }

    @Test
    fun orderedKeysSupportsHidingAnyTabButKeepsAtLeastOne() {
        assertEquals(
            listOf("discover", "music", "profile"),
            BottomTabPrefs.orderedKeys(
                savedOrder = emptyList(),
                showMusic = true,
                showNovel = false,
                showRss = false,
                showTools = false,
                showHome = false,
                showDiscover = true,
                showProfile = true,
            ),
        )
        assertEquals(
            listOf("home"),
            BottomTabPrefs.orderedKeys(
                savedOrder = emptyList(),
                showMusic = false,
                showNovel = false,
                showRss = false,
                showTools = false,
                showHome = false,
                showDiscover = false,
                showProfile = false,
            ),
        )
    }

    @Test
    fun allKeysInOrderKeepsSavedOrderAndAppendsMissingKeys() {
        assertEquals(
            listOf("profile", "music", "comic", "home", "discover", "novel", "rss", "tools"),
            BottomTabPrefs.allKeysInOrder(listOf("profile", "music", "comic", "home")),
        )
    }
}
