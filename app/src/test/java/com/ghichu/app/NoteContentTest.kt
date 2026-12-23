package com.ghichu.app

import com.ghichu.app.data.Block.Image
import com.ghichu.app.data.Block.Text
import com.ghichu.app.data.Edit
import com.ghichu.app.data.NoteContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteContentTest {

    @Test
    fun `ghi chú trống vẫn có một khối chữ để gõ`() {
        assertEquals(listOf(Text("")), NoteContent.normalize(emptyList()))
    }

    @Test
    fun `luôn có khối chữ ở đầu, giữa hai ảnh và ở cuối`() {
        assertEquals(
            listOf(Text(""), Image("a"), Text(""), Image("b"), Text("")),
            NoteContent.normalize(listOf(Image("a"), Image("b"))),
        )
    }

    @Test
    fun `chèn ảnh giữa đoạn chữ thì tách đoạn tại con trỏ`() {
        assertEquals(
            Edit(listOf(Text("Xin "), Image("a"), Text("chào")), 2, 0),
            NoteContent.insertImages(listOf(Text("Xin chào")), 0, 4, listOf("a")),
        )
    }

    @Test
    fun `chèn ảnh ở đầu dòng mới không để lại dòng trống`() {
        assertEquals(
            Edit(listOf(Text("dòng 1"), Image("a"), Text("dòng 2")), 2, 0),
            NoteContent.insertImages(listOf(Text("dòng 1\ndòng 2")), 0, 7, listOf("a")),
        )
    }

    @Test
    fun `chèn nhiều ảnh giữ đúng thứ tự và đặt con trỏ sau ảnh cuối`() {
        val edit = NoteContent.insertImages(listOf(Text("x")), 0, 1, listOf("a", "b", "c"))
        assertEquals(listOf("a", "b", "c"), NoteContent.images(edit.blocks))
        assertEquals(6, edit.focusIndex)
        assertEquals(edit.blocks.lastIndex, edit.focusIndex)
        assertEquals(edit.blocks, NoteContent.normalize(edit.blocks))
    }

    @Test
    fun `không có con trỏ thì ảnh thêm vào cuối`() {
        val blocks = listOf(Text("đầu"), Image("a"), Text("cuối"))
        assertEquals(
            Edit(blocks + Image("b") + Text(""), 4, 0),
            NoteContent.insertImages(blocks, -1, 0, listOf("b")),
        )
    }

    @Test
    fun `vị trí con trỏ vượt quá độ dài vẫn an toàn`() {
        assertEquals(
            listOf(Text("abc"), Image("a"), Text("")),
            NoteContent.insertImages(listOf(Text("abc")), 0, 99, listOf("a")).blocks,
        )
    }

    @Test
    fun `bỏ ảnh thì nối chữ trước và sau ảnh`() {
        assertEquals(
            Edit(listOf(Text("trước\nsau")), 0, 5),
            NoteContent.removeImage(listOf(Text("trước"), Image("a"), Text("sau")), 1),
        )
    }

    @Test
    fun `ghi chú chỉ có ảnh không bị coi là trống`() {
        assertTrue(NoteContent.isEmpty(" ", listOf(Text("\n "))))
        assertFalse(NoteContent.isEmpty("", listOf(Text(""), Image("a"), Text(""))))
    }
}
