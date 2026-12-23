package com.ghichu.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.ghichu.app.R
import com.ghichu.app.data.ImageStore
import com.ghichu.app.data.Note
import com.ghichu.app.util.DateText

class NoteAdapter(
    private val images: ImageStore,
    private val onOpen: (Note) -> Unit,
    private val onLongPress: (Note, View) -> Unit,
) : ListAdapter<Note, NoteAdapter.NoteHolder>(NoteDiff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_note, parent, false)
        return NoteHolder(view)
    }

    override fun onBindViewHolder(holder: NoteHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class NoteHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val thumb: ImageView = view.findViewById(R.id.thumb)
        private val title: TextView = view.findViewById(R.id.title)
        private val snippet: TextView = view.findViewById(R.id.snippet)
        private val meta: TextView = view.findViewById(R.id.meta)
        private val pin: ImageView = view.findViewById(R.id.pin)

        fun bind(note: Note) {
            val noteImages = note.images
            val text = note.plainText

            thumb.isVisible = noteImages.isNotEmpty()
            thumb.load(noteImages.firstOrNull()?.let(images::file))

            title.isVisible = note.title.isNotEmpty()
            title.text = note.title
            snippet.isVisible = text.isNotEmpty()
            snippet.text = text.take(SNIPPET_LENGTH)
            pin.isVisible = note.pinned

            val context = itemView.context
            val date = DateText.short(
                note.updatedAt,
                System.currentTimeMillis(),
                context.getString(R.string.yesterday),
            )
            meta.text =
                if (noteImages.size > 1) {
                    date + " · " + context.getString(R.string.image_count, noteImages.size)
                } else {
                    date
                }

            itemView.setOnClickListener { onOpen(note) }
            itemView.setOnLongClickListener {
                onLongPress(note, itemView)
                true
            }
        }
    }

    private object NoteDiff : DiffUtil.ItemCallback<Note>() {
        override fun areItemsTheSame(oldItem: Note, newItem: Note) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Note, newItem: Note) = oldItem == newItem
    }

    private companion object {
        const val SNIPPET_LENGTH = 300
    }
}
