package com.prism.music

import com.prism.music.ui.tv.coverFlowStart
import com.prism.music.ui.tv.coverPose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The TV speed dial's cover flow: where it opens, and how each cover stands for its distance from the centre. */
class TvCoverFlowTest {
    @Test fun opensOnTheMiddleCover() {
        assertEquals(0, coverFlowStart(0))
        assertEquals(0, coverFlowStart(1))
        assertEquals(4, coverFlowStart(9))
        assertEquals(13, coverFlowStart(27))
        assertEquals(1, coverFlowStart(4))
    }

    @Test fun theCentreFacesYouFullSize() {
        val p = coverPose(0f)
        assertEquals(0f, p.x, 0f)
        assertEquals(0f, p.rotation, 0f)
        assertEquals(1f, p.scale, 0f)
        assertEquals(1f, p.alpha, 0f)
    }

    @Test fun sidesTurnTowardTheCentreAndMirror() {
        val left = coverPose(-1f)
        val right = coverPose(1f)
        assertEquals(-right.x, left.x, 1e-6f)
        assertEquals(-right.rotation, left.rotation, 1e-6f)
        assertTrue("a right-hand cover turns to face left", right.rotation < 0f)
        assertTrue(right.scale < 1f)
    }

    @Test fun furtherCoversStackCloserAndFadeAtTheEdge() {
        val gap1 = coverPose(1f).x - coverPose(0f).x
        val gap2 = coverPose(2f).x - coverPose(1f).x
        assertTrue("the first step is the big one", gap1 > gap2)
        assertEquals(1f, coverPose(3f).alpha, 0f)
        assertEquals(0f, coverPose(5f).alpha, 0f)
        // Halfway through a flow, the cover is part-way out and part-turned.
        val half = coverPose(0.5f)
        assertTrue(half.x > 0f && half.x < coverPose(1f).x)
        assertTrue(half.rotation < 0f && half.rotation > coverPose(1f).rotation)
    }
}
