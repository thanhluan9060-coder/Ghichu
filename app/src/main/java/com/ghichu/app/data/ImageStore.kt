package com.ghichu.app.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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

    /** Tên dễ đọc cho ảnh khi tải ra ngoài, ví dụ "GhiChu_20261223_215100.jpg". */
    fun downloadName(name: String): String {
        val time = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
        return "GhiChu_$time.${file(name).extension}"
    }

    /** Lưu một bản sao vào thư viện ảnh của máy. Từ Android 10 việc này không cần xin quyền. */
    @RequiresApi(Build.VERSION_CODES.Q)
    fun saveToGallery(name: String): Boolean {
        val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file(name).extension)
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, downloadName(name))
            put(MediaStore.MediaColumns.MIME_TYPE, type ?: "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/GhiChu")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val album = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val target = try {
            resolver.insert(album, values)
        } catch (e: RuntimeException) {
            // MediaStore báo lỗi kiểu này khi bộ nhớ có vấn đề hoặc không nhận loại ảnh.
            null
        } ?: return false

        if (!copyTo(name, target)) {
            resolver.delete(target, null, null)
            return false
        }
        val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        resolver.update(target, done, null, null)
        return true
    }

    /** Chép ảnh ra nơi người dùng đã chọn. */
    fun copyTo(name: String, target: Uri): Boolean =
        try {
            val output = context.contentResolver.openOutputStream(target)
            if (output == null) {
                false
            } else {
                output.use { to -> file(name).inputStream().use { from -> from.copyTo(to) } }
                true
            }
        } catch (e: IOException) {
            false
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
