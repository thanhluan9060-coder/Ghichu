package com.ghichu.app

import com.ghichu.app.ui.ZoomState
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomStateTest {
    // Màn hình 1000 x 2000, ảnh ngang 4000 x 3000: vừa khít chiều ngang, tỉ lệ 0,25.
    private val state = ZoomState().apply { setSizes(1000, 2000, 4000, 3000) }

    @Test
    fun `ảnh ban đầu vừa khít và nằm giữa màn hình`() {
        assertEquals(0.25f, state.scale, DELTA)
        assertEquals(0f, state.left, DELTA)
        assertEquals(625f, state.top, DELTA)
    }

    @Test
    fun `phóng to giữ nguyên điểm dưới ngón tay`() {
        val before = (300f - state.left) / state.scale
        state.zoomBy(2f, 300f, 1000f)
        assertEquals(before, (300f - state.left) / state.scale, DELTA)
        assertEquals(2f, state.zoom, DELTA)
    }

    @Test
    fun `không kéo được ảnh ra khỏi màn hình`() {
        state.zoomBy(2f, 500f, 1000f)
        state.panBy(99999f, 99999f)
        assertEquals(0f, state.left, DELTA)
        // Ảnh cao 1500 vẫn thấp hơn màn hình nên luôn nằm giữa theo chiều dọc.
        assertEquals(250f, state.top, DELTA)
    }

    @Test
    fun `thu nhỏ hết cỡ thì về lại vừa khít`() {
        state.zoomBy(3f, 100f, 900f)
        state.zoomBy(0.01f, 100f, 900f)
        assertEquals(1f, state.zoom, DELTA)
        assertEquals(0f, state.left, DELTA)
        assertEquals(625f, state.top, DELTA)
    }

    private companion object {
        const val DELTA = 0.01f
    }
}
