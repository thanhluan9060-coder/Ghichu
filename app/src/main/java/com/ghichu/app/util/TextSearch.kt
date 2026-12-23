package com.ghichu.app.util

import java.text.Normalizer
import java.util.Locale

/**
 * Tìm kiếm hợp với tiếng Việt: gõ không dấu ("cho") thì khớp cả "chợ", "chó", "cho";
 * gõ có dấu ("chợ") thì chỉ khớp đúng "chợ".
 */
object TextSearch {
    private val marks = Regex("\\p{Mn}+")

    fun matches(text: String, query: String): Boolean {
        val words = lower(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return true
        val exact = lower(text)
        val plain = stripMarks(exact)
        return words.all { word ->
            if (stripMarks(word) == word) word in plain else word in exact
        }
    }

    private fun lower(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFC).lowercase(Locale.ROOT)

    private fun stripMarks(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(marks, "").replace('đ', 'd')
}
