package com.ghichu.app.data

/** Nội dung ghi chú là một dãy khối chữ và ảnh xen kẽ nhau. */
sealed interface Block {
    data class Text(val text: String) : Block
    data class Image(val file: String) : Block
}

/** Kết quả sau khi chỉnh dãy khối: nội dung mới và chỗ cần đặt con trỏ. */
data class Edit(val blocks: List<Block>, val focusIndex: Int, val cursor: Int)

/** Các phép biến đổi nội dung, không phụ thuộc Android nên test được trực tiếp. */
object NoteContent {

    /**
     * Bảo đảm luôn có đúng một khối chữ ở đầu, ở cuối và giữa hai ảnh liền nhau,
     * nhờ vậy người dùng gõ được chữ ở bất kỳ vị trí nào quanh ảnh.
     */
    fun normalize(blocks: List<Block>): List<Block> {
        val result = mutableListOf<Block>()
        var text = ""
        for (block in blocks) {
            when (block) {
                is Block.Text -> text = join(text, block.text)
                is Block.Image -> {
                    result += Block.Text(text)
                    result += block
                    text = ""
                }
            }
        }
        result += Block.Text(text)
        return result
    }

    /**
     * Chèn ảnh vào vị trí [cursor] của khối chữ [index].
     * Nếu [index] không phải khối chữ thì ảnh được thêm vào cuối ghi chú.
     */
    fun insertImages(blocks: List<Block>, index: Int, cursor: Int, files: List<String>): Edit {
        val base = normalize(blocks)
        val target = if (base.getOrNull(index) is Block.Text) index else base.lastIndex
        val text = (base[target] as Block.Text).text
        val split = if (target == index) cursor.coerceIn(0, text.length) else text.length
        if (files.isEmpty()) return Edit(base, target, split)

        val result = mutableListOf<Block>()
        result += base.subList(0, target)
        result += Block.Text(text.substring(0, split).removeSuffix("\n"))
        files.forEachIndexed { i, file ->
            if (i > 0) result += Block.Text("")
            result += Block.Image(file)
        }
        result += Block.Text(text.substring(split).removePrefix("\n"))
        result += base.subList(target + 1, base.size)
        return Edit(result, target + files.size * 2, 0)
    }

    /** Bỏ ảnh ở vị trí [index] và nối hai đoạn chữ trước, sau ảnh lại. */
    fun removeImage(blocks: List<Block>, index: Int): Edit {
        val base = normalize(blocks)
        require(base[index] is Block.Image) { "Vị trí $index không phải ảnh" }
        val before = (base[index - 1] as Block.Text).text
        val after = (base[index + 1] as Block.Text).text
        val merged = base.subList(0, index - 1) +
            Block.Text(join(before, after)) +
            base.subList(index + 2, base.size)
        return Edit(merged, index - 1, before.length)
    }

    fun plainText(blocks: List<Block>): String =
        blocks.filterIsInstance<Block.Text>()
            .map { it.text.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")

    fun images(blocks: List<Block>): List<String> =
        blocks.filterIsInstance<Block.Image>().map { it.file }

    fun isEmpty(title: String, blocks: List<Block>): Boolean =
        title.isBlank() && blocks.all { it is Block.Text && it.text.isBlank() }

    private fun join(first: String, second: String): String = when {
        first.isEmpty() -> second
        second.isEmpty() -> first
        else -> first + "\n" + second
    }
}
