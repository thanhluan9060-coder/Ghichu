package com.ghichu.app

import com.ghichu.app.util.TextSearch
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextSearchTest {

    @Test
    fun `gõ không dấu tìm được chữ có dấu`() {
        assertTrue(TextSearch.matches("Đi chợ mua đường", "di cho duong"))
        assertTrue(TextSearch.matches("ĐƯỜNG VỀ NHÀ", "duong"))
    }

    @Test
    fun `gõ có dấu chỉ khớp đúng dấu`() {
        assertTrue(TextSearch.matches("Đi chợ", "chợ"))
        assertFalse(TextSearch.matches("Con chó", "chợ"))
    }

    @Test
    fun `phải có đủ mọi từ`() {
        assertFalse(TextSearch.matches("Đi chợ", "cho hoa"))
        assertTrue(TextSearch.matches("Đi chợ", "   "))
    }
}
