package com.ghichu.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Matrix
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.widget.ImageView
import androidx.appcompat.widget.AppCompatImageView

/** Khung xem ảnh: chụm hai ngón để phóng to, kéo để di chuyển, chạm hai lần để phóng nhanh. */
class ZoomImageView(context: Context, attrs: AttributeSet?) : AppCompatImageView(context, attrs) {

    private val state = ZoomState()
    private val drawMatrix = Matrix()

    private val pinch = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                state.zoomBy(detector.scaleFactor, detector.focusX, detector.focusY)
                refresh()
                return true
            }
        },
    )

    private val touch = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onScroll(
                e1: MotionEvent?,
                e2: MotionEvent,
                distanceX: Float,
                distanceY: Float,
            ): Boolean {
                state.panBy(-distanceX, -distanceY)
                refresh()
                return true
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (state.zoom > 1f) state.reset() else state.zoomBy(DOUBLE_TAP_ZOOM, e.x, e.y)
                refresh()
                return true
            }
        },
    )

    init {
        scaleType = ImageView.ScaleType.MATRIX
    }

    /** Đặt ảnh vừa khít màn hình. Gọi sau khi ảnh đã tải xong. */
    fun fitImage() {
        val image = drawable ?: return
        if (width == 0 || height == 0 || image.intrinsicWidth <= 0 || image.intrinsicHeight <= 0) return
        state.setSizes(width, height, image.intrinsicWidth, image.intrinsicHeight)
        refresh()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        fitImage()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        pinch.onTouchEvent(event)
        touch.onTouchEvent(event)
        return true
    }

    private fun refresh() {
        drawMatrix.setScale(state.scale, state.scale)
        drawMatrix.postTranslate(state.left, state.top)
        imageMatrix = drawMatrix
    }

    private companion object {
        const val DOUBLE_TAP_ZOOM = 2.5f
    }
}
