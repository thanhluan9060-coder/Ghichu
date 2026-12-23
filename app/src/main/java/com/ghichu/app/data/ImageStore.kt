package com.ghichu.app.data

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * Giữ ảnh của ghi chú trong thư mục riêng của ứng dụng.
 * Ảnh được chép vào đây nên xóa ảnh gốc trong thư viện cũng không ảnh hưởng ghi chú.
 */
class ImageStore(private val context: Context) {

    private val dir: File
        get() = File(context.filesDir, "images").apply { mkdirs() }

    fun file(name: String): File = File(dir, name)

    /** Địa chỉ để ứng dụng khác (máy ảnh, xem ảnh, chia sẻ) đọc hoặc ghi được tệp ảnh. */
    fun uri(name: String): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.files", file(name))

    fun newPhotoName(): String = "${UUID.randomUUID()}.jpg"

    /** Chép ảnh người dùng chọn vào ứng dụng. Trả về null nếu không đọc được ảnh. */
    fun copyFrom(source: Uri): String? {
        val type = context.contentResolver.getType(source)
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(type) ?: "jpg"
        val name = "${UUID.randomUUID()}.$extension"
        val target = file(name)
        return try {
            val input = context.contentResolver.openInputStream(source) ?: return null
            input.use { from -> target.outputStream().use { to -> from.copyTo(to) } }
            name
        } catch (e: IOException) {
            target.delete()
            null
        } catch (e: SecurityException) {
            target.delete()
            null
        }
    }

    fun delete(name: String) {
        file(name).delete()
    }

    /**
     * Dọn ảnh không còn ghi chú nào dùng (ví dụ ứng dụng bị tắt giữa lúc đang thêm ảnh).
     * Chỉ xóa tệp cũ hơn một ngày để không đụng vào ảnh đang được thêm.
     */
    fun deleteUnused(used: Set<String>) {
        val limit = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        dir.listFiles().orEmpty()
            .filter { it.name !in used && it.lastModified() < limit }
            .forEach { it.delete() }
    }
}
