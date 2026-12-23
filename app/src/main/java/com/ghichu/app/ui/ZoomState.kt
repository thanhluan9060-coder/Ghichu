package com.ghichu.app.ui

/**
 * Tính vị trí và độ phóng của ảnh khi người dùng chụm, kéo hoặc chạm hai lần.
 * Không phụ thuộc Android nên test được trực tiếp.
 */
class ZoomState {
    /** 1 nghĩa là ảnh vừa khít màn hình. */
    var zoom = 1f
        private set

    /** Độ lệch của tâm ảnh so với tâm màn hình, tính bằng điểm ảnh. */
    private var panX = 0f
    private var panY = 0f

    private var viewWidth = 0f
    private var viewHeight = 0f
    private var imageWidth = 0f
    private var imageHeight = 0f
    private var fit = 1f

    val scale: Float get() = fit * zoom
    val left: Float get() = (viewWidth - imageWidth * scale) / 2 + panX
    val top: Float get() = (viewHeight - imageHeight * scale) / 2 + panY

    fun setSizes(viewWidth: Int, viewHeight: Int, imageWidth: Int, imageHeight: Int) {
        this.viewWidth = viewWidth.toFloat()
        this.viewHeight = viewHeight.toFloat()
        this.imageWidth = imageWidth.toFloat()
        this.imageHeight = imageHeight.toFloat()
        fit = minOf(this.viewWidth / this.imageWidth, this.viewHeight / this.imageHeight)
        reset()
    }

    fun reset() {
        zoom = 1f
        panX = 0f
        panY = 0f
    }

    /** Phóng to hoặc thu nhỏ, giữ nguyên điểm ảnh nằm dưới ngón tay tại ([focusX], [focusY]). */
    fun zoomBy(factor: Float, focusX: Float, focusY: Float) {
        val newZoom = (zoom * factor).coerceIn(1f, MAX_ZOOM)
        val change = newZoom / zoom
        val x = focusX - viewWidth / 2
        val y = focusY - viewHeight / 2
        panX = x - (x - panX) * change
        panY = y - (y - panY) * change
        zoom = newZoom
        keepInside()
    }

    fun panBy(dx: Float, dy: Float) {
        panX += dx
        panY += dy
        keepInside()
    }

    /** Không cho kéo ảnh ra khỏi màn hình. */
    private fun keepInside() {
        val maxX = maxOf(0f, (imageWidth * scale - viewWidth) / 2)
        val maxY = maxOf(0f, (imageHeight * scale - viewHeight) / 2)
        panX = panX.coerceIn(-maxX, maxX)
        panY = panY.coerceIn(-maxY, maxY)
    }

    private companion object {
        const val MAX_ZOOM = 6f
    }
}
