package io.legado.app.ui.book.read.page.delegate

import io.legado.app.ui.book.read.page.entities.PageDirection
import kotlin.math.PI
import kotlin.math.cos

/**
 * 掌阅水波纹翻页的可见规律。
 *
 * 它不是以触点为中心的圆形涟漪，而是旧页与新页在一条很宽的横向过渡带里
 * 同时可见：新页从翻页侧进入，旧页留在原位，二者按 x 坐标做灰阶叠影。
 */
object WaterRipplePageEffect {

    /** 过渡带半宽，单位是页面宽度。总宽度约为 0.70 个页面。 */
    const val FEATHER = 0.35f

    /** 与样稿一致的 smoothstep 采样点，用于生成横向 Alpha 渐变。 */
    val GRADIENT_STOPS = floatArrayOf(
        0f, .03f, .10f, .22f, .35f, .50f, .65f, .78f, .90f, .97f, 1f
    )

    fun clampProgress(progress: Float): Float = progress.coerceIn(0f, 1f)

    fun smoothStep(t: Float): Float {
        val v = t.coerceIn(0f, 1f)
        return v * v * (3f - 2f * v)
    }

    fun easeInOut(progress: Float): Float {
        val v = clampProgress(progress)
        return .5f - .5f * cos(PI.toFloat() * v)
    }

    /**
     * 波前中心位置。0 表示刚进入翻页侧，1 表示已经到达另一侧。
     */
    fun front(progress: Float): Float {
        val p = easeInOut(progress)
        return -FEATHER + p * (1f + 2f * FEATHER)
    }

    /**
     * x 处新页的不透明度。
     *
     * 向后翻：新页从右侧出现，x 越大权重越大。
     * 向前翻：新页从左侧出现，x 越小权重越大。
     */
    fun newPageAlpha(
        x: Float,
        width: Float,
        progress: Float,
        direction: PageDirection
    ): Float {
        if (direction != PageDirection.NEXT && direction != PageDirection.PREV) return 0f
        if (progress <= 0f) return 0f
        if (progress >= 1f) return 1f
        if (width <= 0f) return 0f
        val front = front(progress)
        val distanceFromLeadingEdge = when (direction) {
            PageDirection.PREV -> x / width
            else -> (width - x) / width
        }
        val t = (distanceFromLeadingEdge - (front - FEATHER)) / (2f * FEATHER)
        return 1f - smoothStep(t)
    }

}
