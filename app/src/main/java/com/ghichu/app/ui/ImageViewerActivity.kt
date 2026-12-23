package com.ghichu.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import coil.load
import coil.size.Precision
import coil.size.Scale
import com.ghichu.app.R
import com.ghichu.app.data.ImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Xem một ảnh trong ghi chú ở kích thước lớn và tải ảnh về máy. */
class ImageViewerActivity : AppCompatActivity() {

    private lateinit var images: ImageStore
    private lateinit var name: String
    private lateinit var downloadButton: View

    /** Chỉ dùng cho Android 8 và 9: người dùng tự chọn nơi lưu, nhờ vậy không cần xin quyền. */
    private val chooseLocation = registerForActivityResult(
        ActivityResultContracts.CreateDocument("image/*")
    ) { target ->
        if (target != null) save(R.string.image_saved) { images.copyTo(name, target) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Nền luôn đen nên chữ và biểu tượng trên thanh trạng thái luôn là màu sáng.
        enableEdgeToEdge(
            SystemBarStyle.dark(Color.TRANSPARENT),
            SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_image_viewer)
        findViewById<View>(R.id.root).padForSystemBars()

        images = ImageStore(applicationContext)
        name = requireNotNull(intent.getStringExtra(EXTRA_NAME))

        val imageView = findViewById<ZoomImageView>(R.id.image)
        imageView.load(images.file(name)) {
            // Đủ nét để phóng to mà không tốn quá nhiều bộ nhớ. Ảnh tải về vẫn là ảnh gốc.
            size(MAX_SIZE)
            scale(Scale.FIT)
            precision(Precision.INEXACT)
            listener(onSuccess = { _, _ -> imageView.fitImage() })
        }

        findViewById<View>(R.id.back).setOnClickListener { finish() }
        downloadButton = findViewById(R.id.download)
        downloadButton.setOnClickListener { download() }
    }

    private fun download() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            save(R.string.image_saved_to_gallery) { images.saveToGallery(name) }
        } else {
            chooseLocation.launch(images.downloadName(name))
        }
    }

    private fun save(successMessage: Int, write: () -> Boolean) {
        // Khóa nút trong lúc lưu để bấm liền tay không tạo ra nhiều bản giống nhau.
        downloadButton.isEnabled = false
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) { write() }
            downloadButton.isEnabled = true
            val message = if (saved) successMessage else R.string.image_save_failed
            Toast.makeText(this@ImageViewerActivity, message, Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        private const val EXTRA_NAME = "image_name"
        private const val MAX_SIZE = 2560

        fun intent(context: Context, name: String): Intent =
            Intent(context, ImageViewerActivity::class.java).putExtra(EXTRA_NAME, name)
    }
}
