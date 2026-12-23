package io.legado.app.ui.book.read.page.delegate

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.view.MotionEvent
import io.legado.app.help.config.AppConfig
import io.legado.app.ui.book.read.page.ReadView
import io.legado.app.ui.book.read.page.entities.PageDirection
import io.legado.app.utils.canvasrecorder.CanvasRecorder

/**
 * 掌阅水波纹的纯软件模拟。
 *
 * 没有调用任何 iReader/EPDC 接口：翻页时保留旧页快照，把新页快照按一个
 * 很宽的横向灰阶渐变叠上去。方向由翻页方向决定，和手指落点无关。
 */
class RipplePageDelegate(readView: ReadView) : HorizontalPageDelegate(readView) {

    private val maskPaint = Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private var rippleProgress = 0f

    override fun nextPageByAnim(animationSpeed: Int) {
        isCancel = false
        super.nextPageByAnim(animationSpeed)
    }

    override fun prevPageByAnim(animationSpeed: Int) {
        isCancel = false
        super.prevPageByAnim(animationSpeed)
    }

    override fun onTouch(event: MotionEvent) {
        if (event.action == MotionEvent.ACTION_CANCEL) {
            isCancel = true
            if (!scroller.isFinished) {
                scroller.abortAnimation()
            }
            stopScroll()
            return
        }
        super.onTouch(event)
    }

    override fun onAnimStart(animationSpeed: Int) {
        if (isCancel) {
            stopScroll()
            return
        }
        rippleProgress = 0f
        // startScroll 的 dx 等于 viewWidth，因此传入的 animationSpeed 就是本次翻页时长。
        startScroll(0, 0, viewWidth, 0, AppConfig.ripplePageAnimSpeed)
    }

    override fun computeScroll() {
        if (!isStarted) return
        if (scroller.computeScrollOffset()) {
            rippleProgress = if (viewWidth > 0) {
                scroller.currX.toFloat() / viewWidth
            } else {
                1f
            }
            readView.invalidate()
        } else {
            rippleProgress = 1f
            onAnimStop()
            stopScroll()
        }
    }

    override fun onAnimStop() {
        if (!isCancel) {
            readView.fillPage(mDirection)
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (!isRunning || !isStarted) return
        val newRecorder = newPageRecorder() ?: return
        if (curRecorder.width <= 0 || newRecorder.width <= 0) return

        val progress = WaterRipplePageEffect.clampProgress(rippleProgress)
        val front = WaterRipplePageEffect.front(progress)
        val feather = WaterRipplePageEffect.FEATHER
        val width = viewWidth.toFloat()
        val (startX, endX) = when (mDirection) {
            PageDirection.PREV -> {
                width * (front - feather) to width * (front + feather)
            }

            else -> {
                width * (1f - front - feather) to width * (1f - front + feather)
            }
        }

        val stops = WaterRipplePageEffect.GRADIENT_STOPS
        val colors = IntArray(stops.size)
        for (i in stops.indices) {
            val alpha = WaterRipplePageEffect.smoothStep(stops[i])
            val a = if (mDirection == PageDirection.PREV) 1f - alpha else alpha
            colors[i] = Color.argb((a * 255f).toInt(), 0, 0, 0)
        }
        maskPaint.shader = LinearGradient(
            startX, 0f, endX, 0f, colors, stops, Shader.TileMode.CLAMP
        )

        canvas.save()
        curRecorder.draw(canvas)
        val layer = canvas.saveLayer(0f, 0f, viewWidth.toFloat(), viewHeight.toFloat(), null)
        newRecorder.draw(canvas)
        canvas.drawRect(0f, 0f, viewWidth.toFloat(), viewHeight.toFloat(), maskPaint)
        canvas.restoreToCount(layer)
        canvas.restore()
    }

    private fun newPageRecorder(): CanvasRecorder? = when (mDirection) {
        PageDirection.PREV -> prevRecorder
        PageDirection.NEXT -> nextRecorder
        else -> null
    }

}
