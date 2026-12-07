package com.prism.music

import com.prism.music.ui.tv.TvItem
import com.prism.music.ui.tv.dialPages
import com.prism.music.ui.tv.dialTurn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The TV speed dial's pages (3 × 3, at most three) and how Left and Right turn them. */
class TvHomeDialTest {
    private fun items(n: Int) = List(n) { TvItem("i$it", "Item $it", null, null) }

    @Test fun ninePerPageAtMostThreePages() {
        assertEquals(listOf(9, 9, 4), dialPages(items(22)).map { it.size })
        assertEquals(listOf(9, 9, 9), dialPages(items(40)).map { it.size })
        assertEquals(emptyList<Int>(), dialPages(items(0)).map { it.size })
    }

    @Test fun rightFromTheRightColumnGoesToTheNextPageSameRow() {
        val pages = listOf(9, 9, 4)
        assertEquals(1 to 3, dialTurn(0, 5, right = true, pages = pages))   // row 1, right column → next page, row 1, left
        assertNull(dialTurn(0, 4, right = true, pages = pages))              // the middle column moves within the page
        assertEquals(2 to 3, dialTurn(1, 5, right = true, pages = pages))   // the short last page has a tile on row 1
        assertEquals(2 to 3, dialTurn(1, 8, right = true, pages = pages))   // row 2 there is empty: its last tile
        assertNull(dialTurn(2, 3, right = true, pages = pages))              // no page after the last
    }

    @Test fun leftFromTheLeftColumnGoesToThePageBeforeSameRow() {
        val pages = listOf(9, 9, 4)
        assertEquals(0 to 5, dialTurn(1, 3, right = false, pages = pages))
        assertNull(dialTurn(0, 3, right = false, pages = pages))             // the first page: Left goes to the side navigation
        assertNull(dialTurn(1, 4, right = false, pages = pages))
    }

    @Test fun theLastTileOfAShortPageTurnsRight() {
        // Page 0 has 7 tiles: tile 6 (row 2, left column) is the page's last, so Right turns the page.
        assertEquals(1 to 6, dialTurn(0, 6, right = true, pages = listOf(7, 9)))
    }
}
