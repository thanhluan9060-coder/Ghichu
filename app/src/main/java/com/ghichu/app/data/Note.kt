package com.ghichu.app.data

data class Note(
    /** 0 nghĩa là ghi chú chưa được lưu lần nào. */
    val id: Long = 0L,
    val title: String = "",
    val blocks: List<Block> = NoteContent.normalize(emptyList()),
    val pinned: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    val images: List<String> get() = NoteContent.images(blocks)
    val plainText: String get() = NoteContent.plainText(blocks)
}
