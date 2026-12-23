package io.legado.app

import io.legado.app.ui.book.read.page.delegate.WaterRipplePageEffect
import io.legado.app.ui.book.read.page.entities.PageDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterRipplePageEffectTest {

    private val width = 1000f

    @Test
    fun endpointsAreCleanOldAndNewPages() {
        for (direction in listOf(PageDirection.NEXT, PageDirection.PREV)) {
            assertEquals(
                0f,
                WaterRipplePageEffect.newPageAlpha(100f, width, 0f, direction),
                0f
            )
            assertEquals(
                1f,
                WaterRipplePageEffect.newPageAlpha(100f, width, 1f, direction),
                0f
            )
        }
    }

    @Test
    fun nextPageEntersFromRight() {
        val p = .5f
        val right = WaterRipplePageEffect.newPageAlpha(800f, width, p, PageDirection.NEXT)
        val center = WaterRipplePageEffect.newPageAlpha(500f, width, p, PageDirection.NEXT)
        val left = WaterRipplePageEffect.newPageAlpha(200f, width, p, PageDirection.NEXT)
        assertTrue(right > center)
        assertTrue(center > left)
        assertEquals(.5f, center, .0001f)
    }

    @Test
    fun prevPageEntersFromLeft() {
        val p = .5f
        val left = WaterRipplePageEffect.newPageAlpha(200f, width, p, PageDirection.PREV)
        val center = WaterRipplePageEffect.newPageAlpha(500f, width, p, PageDirection.PREV)
        val right = WaterRipplePageEffect.newPageAlpha(800f, width, p, PageDirection.PREV)
        assertTrue(left > center)
        assertTrue(center > right)
        assertEquals(.5f, center, .0001f)
    }

    @Test
    fun transitionBandIsBroadEnoughForDoubleExposure() {
        // 在中间进度，页面中部同时保留旧页和新页，而不是一条硬切边
        val alpha = WaterRipplePageEffect.newPageAlpha(500f, width, .5f, PageDirection.NEXT)
        assertTrue(alpha > .2f && alpha < .8f)
        val leftEdge = WaterRipplePageEffect.newPageAlpha(0f, width, .5f, PageDirection.NEXT)
        val rightEdge = WaterRipplePageEffect.newPageAlpha(width, width, .5f, PageDirection.NEXT)
        assertEquals(0f, leftEdge, .001f)
        assertEquals(1f, rightEdge, .001f)
    }

    @Test
    fun softnessStaysInsideLateBand() {
        // 波前过半后，页面上仍有相当宽的一段处于混合状态
        val p = .6f
        val a = WaterRipplePageEffect.newPageAlpha(300f, width, p, PageDirection.NEXT)
        val b = WaterRipplePageEffect.newPageAlpha(600f, width, p, PageDirection.NEXT)
        assertTrue(a in 0.05f..0.95f)
        assertTrue(b > a)
    }

}
