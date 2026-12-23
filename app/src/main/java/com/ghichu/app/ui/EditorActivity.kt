package com.ghichu.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ShareCompat
import androidx.core.view.isVisible
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.lifecycleScope
import coil.load
import com.ghichu.app.R
import com.ghichu.app.data.Block
import com.ghichu.app.data.Edit
import com.ghichu.app.data.ImageStore
import com.ghichu.app.data.Note
import com.ghichu.app.data.NoteContent
import com.ghichu.app.data.NoteStore
import com.ghichu.app.util.DateText
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Màn hình soạn ghi chú. Mỗi khối chữ là một EditText, mỗi ảnh là một khung ảnh,
 * xếp dọc trong [blocksView].
 *
 * Ghi chú cũ tự lưu khi rời màn hình. Ghi chú mới thì hỏi lưu hay không khi thoát; trong lúc viết
 * nó vẫn được lưu nháp để không mất chữ nếu máy tắt ứng dụng, và bản nháp bị xóa khi chọn không lưu.
 */
class EditorActivity : AppCompatActivity() {

    private lateinit var store: NoteStore
    private lateinit var images: ImageStore

    /** Bản ghi chú đã lưu gần nhất, dùng để biết người dùng có sửa gì không. */
    private lateinit var note: Note
    private var deleted = false

    /** Đúng khi đang viết ghi chú mới mà người dùng chưa xác nhận lưu. */
    private var isNew = false

    private lateinit var titleView: EditText
    private lateinit var blocksView: LinearLayout
    private lateinit var scroll: NestedScrollView
    private lateinit var progress: View
    private lateinit var pinItem: MenuItem

    /** Chỗ sẽ chèn ảnh, ghi lại trước khi mở thư viện hoặc máy ảnh. */
    private var insertIndex = AT_END
    private var insertCursor = 0

    /** Tệp mà ứng dụng máy ảnh đang ghi vào. */
    private var pendingPhoto: String? = null

    /** Ảnh vừa thêm, cần cuộn tới khi tải xong. */
    private var imageToReveal: String? = null

    private val pickImages = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_IMAGES_PER_PICK)
    ) { uris -> if (uris.isNotEmpty()) copyAndInsert(uris) }

    private val takePhoto = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { taken ->
        val photo = pendingPhoto
        pendingPhoto = null
        if (photo != null) {
            if (taken && images.file(photo).length() > 0L) insertImages(listOf(photo))
            else images.delete(photo)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editor)
        findViewById<View>(R.id.root).padForSystemBars()

        store = NoteStore.get(this)
        images = ImageStore(applicationContext)

        val id = savedInstanceState?.getLong(STATE_ID) ?: intent.getLongExtra(EXTRA_ID, 0L)
        note = (if (id != 0L) store.get(id) else null) ?: Note()
        isNew = savedInstanceState?.getBoolean(STATE_NEW) ?: (note.id == 0L)
        savedInstanceState?.let {
            insertIndex = it.getInt(STATE_INSERT_INDEX, AT_END)
            insertCursor = it.getInt(STATE_INSERT_CURSOR, 0)
            pendingPhoto = it.getString(STATE_PHOTO)
        }

        setUpToolbar()
        setUpContent()
        onBackPressedDispatcher.addCallback(this) { leave() }

        if (isNew && savedInstanceState == null) {
            // Ghi chú mới: mở sẵn bàn phím để viết ngay.
            window.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            )
            blocksView.getChildAt(0).requestFocus()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(STATE_ID, note.id)
        outState.putBoolean(STATE_NEW, isNew)
        outState.putInt(STATE_INSERT_INDEX, insertIndex)
        outState.putInt(STATE_INSERT_CURSOR, insertCursor)
        outState.putString(STATE_PHOTO, pendingPhoto)
    }

    override fun onPause() {
        super.onPause()
        save()
    }

    private fun setUpToolbar() {
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.setNavigationOnClickListener { leave() }
        toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_save -> saveAndClose()
                R.id.action_pin -> togglePin()
                R.id.action_share -> share()
                R.id.action_delete -> confirmDelete()
                else -> return@setOnMenuItemClickListener false
            }
            true
        }
        toolbar.menu.findItem(R.id.action_save).setVisible(isNew)
        pinItem = toolbar.menu.findItem(R.id.action_pin)
        showPinState()
    }

    private fun setUpContent() {
        titleView = findViewById(R.id.title)
        blocksView = findViewById(R.id.blocks)
        scroll = findViewById(R.id.scroll)
        progress = findViewById(R.id.progress)

        titleView.setText(note.title)
        // Tiêu đề dài thì xuống dòng, còn phím Enter chuyển sang phần nội dung.
        titleView.setHorizontallyScrolling(false)
        titleView.maxLines = Int.MAX_VALUE

        val edited = findViewById<TextView>(R.id.edited)
        edited.isVisible = note.id != 0L
        if (note.id != 0L) {
            val time = DateText.short(
                note.updatedAt,
                System.currentTimeMillis(),
                getString(R.string.yesterday),
            )
            edited.text = getString(R.string.edited_at, time)
        }

        render(note.blocks)

        // Chạm vào khoảng trống phía dưới thì viết tiếp ở cuối ghi chú.
        findViewById<View>(R.id.page).setOnClickListener {
            val last = blocksView.getChildAt(blocksView.childCount - 1) as EditText
            last.requestFocus()
            last.setSelection(last.length())
            getSystemService(InputMethodManager::class.java).showSoftInput(last, 0)
        }
        findViewById<View>(R.id.add_image).setOnClickListener {
            rememberCursor()
            pickImages.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        findViewById<View>(R.id.take_photo).setOnClickListener {
            rememberCursor()
            openCamera()
        }
    }

    // ---- Hiển thị và đọc nội dung ----

    private fun render(blocks: List<Block>) {
        blocksView.removeAllViews()
        for (block in blocks) {
            when (block) {
                is Block.Text -> addTextView(block.text)
                is Block.Image -> addImageView(block.file)
            }
        }
        if (blocks.size == 1) (blocksView.getChildAt(0) as EditText).setHint(R.string.body_hint)
    }

    private fun addTextView(text: String) {
        val view = layoutInflater.inflate(R.layout.item_text_block, blocksView, false) as EditText
        view.setText(text)
        blocksView.addView(view)
    }

    private fun addImageView(name: String) {
        val view = layoutInflater.inflate(R.layout.item_image_block, blocksView, false)
        view.tag = name
        val imageView = view.findViewById<ShapeableImageView>(R.id.image)
        imageView.load(images.file(name)) {
            listener(onSuccess = { _, _ -> revealIfNew(name, view) })
        }
        imageView.setOnClickListener { openImage(name) }
        view.findViewById<View>(R.id.remove).setOnClickListener { confirmRemoveImage(view) }
        blocksView.addView(view)
    }

    private fun currentBlocks(): List<Block> =
        List(blocksView.childCount) { i ->
            val view = blocksView.getChildAt(i)
            if (view is EditText) Block.Text(view.text.toString())
            else Block.Image(view.tag as String)
        }

    private fun showEdit(edit: Edit) {
        render(edit.blocks)
        val target = blocksView.getChildAt(edit.focusIndex) as EditText
        target.requestFocus()
        target.setSelection(edit.cursor.coerceIn(0, target.length()))
    }

    // ---- Ảnh ----

    private fun rememberCursor() {
        val focused = blocksView.focusedChild as? EditText
        insertIndex = if (focused != null) blocksView.indexOfChild(focused) else AT_END
        insertCursor = focused?.selectionStart ?: 0
    }

    private fun openCamera() {
        val name = images.newPhotoName()
        pendingPhoto = name
        try {
            takePhoto.launch(images.uri(name))
        } catch (e: ActivityNotFoundException) {
            pendingPhoto = null
            toast(getString(R.string.no_camera_app))
        }
    }

    private fun copyAndInsert(uris: List<Uri>) {
        progress.isVisible = true
        lifecycleScope.launch {
            val names = withContext(Dispatchers.IO) { uris.mapNotNull(images::copyFrom) }
            progress.isVisible = false
            if (names.isNotEmpty()) insertImages(names)
            val failed = uris.size - names.size
            if (failed > 0) toast(getString(R.string.images_failed, failed))
        }
    }

    private fun insertImages(names: List<String>) {
        imageToReveal = names.first()
        showEdit(NoteContent.insertImages(currentBlocks(), insertIndex, insertCursor, names))
        save()
    }

    /** Ảnh chỉ có chiều cao thật sau khi tải xong, nên lúc đó mới cuộn tới được. */
    private fun revealIfNew(name: String, view: View) {
        if (name != imageToReveal) return
        imageToReveal = null
        scroll.post { scroll.smoothScrollTo(0, blocksView.top + view.top) }
    }

    private fun openImage(name: String) {
        startActivity(ImageViewerActivity.intent(this, name))
    }

    private fun confirmRemoveImage(view: View) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.remove_image_question)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.remove) { _, _ ->
                val index = blocksView.indexOfChild(view)
                if (index >= 0) {
                    showEdit(NoteContent.removeImage(currentBlocks(), index))
                    save()
                }
            }
            .show()
    }

    // ---- Lưu, ghim, chia sẻ, xóa ----

    /** Rời màn hình bằng nút quay lại. Ghi chú mới có nội dung thì hỏi lưu hay không. */
    private fun leave() {
        when {
            progress.isVisible -> toast(getString(R.string.wait_for_images))
            isNew && !isEmptyNow() -> askToSave()
            else -> finish()
        }
    }

    private fun askToSave() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.save_note_question)
            .setMessage(R.string.save_note_body)
            .setNeutralButton(R.string.keep_writing, null)
            .setNegativeButton(R.string.dont_save) { _, _ ->
                deleteNote()
                finish()
            }
            .setPositiveButton(R.string.save) { _, _ -> saveAndClose() }
            .show()
    }

    /** Xác nhận lưu ghi chú mới rồi quay về danh sách. */
    private fun saveAndClose() {
        when {
            progress.isVisible -> toast(getString(R.string.wait_for_images))
            isEmptyNow() -> toast(getString(R.string.nothing_to_save))
            else -> {
                isNew = false
                save()
                toast(getString(R.string.note_saved))
                finish()
            }
        }
    }

    private fun isEmptyNow(): Boolean =
        NoteContent.isEmpty(titleView.text.toString(), currentBlocks())

    private fun save() {
        if (deleted) return
        val title = titleView.text.toString().trim()
        val blocks = currentBlocks()

        if (NoteContent.isEmpty(title, blocks)) {
            if (note.id == 0L) return
            if (isFinishing) {
                deleteNote()
                return
            }
        }
        if (title == note.title && blocks == note.blocks) return

        val removedImages = note.images - NoteContent.images(blocks).toSet()
        note = store.save(note.copy(title = title, blocks = blocks))
        removedImages.forEach(images::delete)
    }

    private fun togglePin() {
        note = note.copy(pinned = !note.pinned)
        if (note.id != 0L) store.setPinned(note.id, note.pinned)
        showPinState()
    }

    private fun showPinState() {
        pinItem.setIcon(if (note.pinned) R.drawable.ic_pin_filled else R.drawable.ic_pin)
        pinItem.setTitle(if (note.pinned) R.string.unpin else R.string.pin)
    }

    private fun share() {
        val title = titleView.text.toString().trim()
        val blocks = currentBlocks()
        if (NoteContent.isEmpty(title, blocks)) {
            toast(getString(R.string.nothing_to_share))
            return
        }
        val text = listOf(title, NoteContent.plainText(blocks))
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
        val files = NoteContent.images(blocks)
        val builder = ShareCompat.IntentBuilder(this)
            .setType(if (files.isEmpty()) "text/plain" else "image/*")
            .setText(text)
        if (title.isNotEmpty()) builder.setSubject(title)
        files.forEach { builder.addStream(images.uri(it)) }
        builder.startChooser()
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_note_question)
            .setMessage(R.string.delete_note_body)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                deleteNote()
                finish()
            }
            .show()
    }

    private fun deleteNote() {
        deleted = true
        if (note.id != 0L) store.delete(note.id)
        (note.images + NoteContent.images(currentBlocks())).toSet().forEach(images::delete)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    companion object {
        private const val EXTRA_ID = "note_id"
        private const val STATE_ID = "note_id"
        private const val STATE_NEW = "is_new"
        private const val STATE_INSERT_INDEX = "insert_index"
        private const val STATE_INSERT_CURSOR = "insert_cursor"
        private const val STATE_PHOTO = "pending_photo"
        private const val AT_END = -1
        private const val MAX_IMAGES_PER_PICK = 20

        fun intent(context: Context, noteId: Long = 0L): Intent =
            Intent(context, EditorActivity::class.java).putExtra(EXTRA_ID, noteId)
    }
}
