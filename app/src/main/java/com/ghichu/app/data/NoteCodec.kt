package com.ghichu.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Chuyển nội dung ghi chú sang JSON để lưu vào cơ sở dữ liệu và ngược lại. */
object NoteCodec {
    private const val TEXT = "text"
    private const val IMAGE = "image"

    fun encode(blocks: List<Block>): String {
        val array = JSONArray()
        for (block in blocks) {
            val item = JSONObject()
            when (block) {
                is Block.Text -> item.put(TEXT, block.text)
                is Block.Image -> item.put(IMAGE, block.file)
            }
            array.put(item)
        }
        return array.toString()
    }

    fun decode(json: String): List<Block> {
        val array = JSONArray(json)
        val blocks = List(array.length()) { i ->
            val item = array.getJSONObject(i)
            if (item.has(IMAGE)) Block.Image(item.getString(IMAGE))
            else Block.Text(item.getString(TEXT))
        }
        return NoteContent.normalize(blocks)
    }
}
