package com.ghichu.app.ui

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.ghichu.app.R
import com.ghichu.app.data.ImageStore
import com.ghichu.app.data.Note
import com.ghichu.app.data.NoteStore
import com.ghichu.app.util.TextSearch
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Màn hình chính: danh sách ghi chú và ô tìm kiếm. */
class MainActivity : AppCompatActivity() {

    private lateinit var store: NoteStore
    private lateinit var images: ImageStore
    private lateinit var adapter: NoteAdapter

    private lateinit var list: RecyclerView
    private lateinit var search: EditText
    private lateinit var empty: View
    private lateinit var emptyTitle: TextView
    private lateinit var emptyBody: TextView

    /** null nghĩa là chưa đọc xong dữ liệu. */
    private var notes: List<Note>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.root).padForSystemBars()

        store = NoteStore.get(this)
        images = ImageStore(applicationContext)
        adapter = NoteAdapter(
            images = images,
            onOpen = { note -> startActivity(EditorActivity.intent(this, note.id)) },
            onLongPress = ::showNoteMenu,
        )

        list = findViewById(R.id.list)
        list.layoutManager = StaggeredGridLayoutManager(
            resources.getInteger(R.integer.note_columns),
            StaggeredGridLayoutManager.VERTICAL,
        )
        list.adapter = adapter

        empty = findViewById(R.id.empty)
        emptyTitle = findViewById(R.id.empty_title)
        emptyBody = findViewById(R.id.empty_body)

        search = findViewById(R.id.search)
        search.doAfterTextChanged { show() }

        findViewById<View>(R.id.add).setOnClickListener {
            startActivity(EditorActivity.intent(this))
        }

        if (savedInstanceState == null) {
            lifecycleScope.launch(Dispatchers.IO) {
                images.deleteUnused(store.all().flatMap { it.images }.toSet())
            }
        }
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun reload() {
        lifecycleScope.launch {
            notes = withContext(Dispatchers.IO) { store.all() }
            show()
        }
    }

    private fun show() {
        val all = notes ?: return
        val query = search.text.toString()
        val found = all.filter { TextSearch.matches(it.title + "\n" + it.plainText, query) }
        val firstBefore = adapter.currentList.firstOrNull()?.id
        adapter.submitList(found) {
            // Có ghi chú mới lên đầu danh sách thì cuộn về đầu để người dùng thấy nó.
            if (found.firstOrNull()?.id != firstBefore) list.scrollToPosition(0)
            updateEmptyState(all.isEmpty(), query.trim())
        }
    }

    private fun updateEmptyState(noNotes: Boolean, query: String) {
        empty.isVisible = adapter.currentList.isEmpty()
        if (noNotes) {
            emptyTitle.setText(R.string.empty_title)
            emptyBody.setText(R.string.empty_body)
        } else {
            emptyTitle.setText(R.string.no_result_title)
            emptyBody.text = getString(R.string.no_result_body, query)
        }
    }

    private fun showNoteMenu(note: Note, anchor: View) {
        PopupMenu(this, anchor).apply {
            menu.add(if (note.pinned) R.string.unpin else R.string.pin)
                .setOnMenuItemClickListener {
                    store.setPinned(note.id, !note.pinned)
                    reload()
                    true
                }
            menu.add(R.string.delete)
                .setOnMenuItemClickListener {
                    confirmDelete(note)
                    true
                }
        }.show()
    }

    private fun confirmDelete(note: Note) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_note_question)
            .setMessage(R.string.delete_note_body)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                store.delete(note.id)
                note.images.forEach(images::delete)
                reload()
            }
            .show()
    }
}
