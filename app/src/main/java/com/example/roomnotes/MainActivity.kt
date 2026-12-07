package com.example.roomnotes

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.roomnotes.data.AppDatabase
import com.example.roomnotes.data.Comment
import com.example.roomnotes.data.NoteWithDetails
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

class MainActivity : AppCompatActivity() {
    private val database by lazy { AppDatabase.getInstance(applicationContext) }
    private lateinit var notesContainer: LinearLayout
    private lateinit var titleInput: EditText
    private lateinit var contentInput: EditText
    private lateinit var tagsInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        notesContainer = findViewById(R.id.notesContainer)
        titleInput = findViewById(R.id.editTitle)
        contentInput = findViewById(R.id.editContent)
        tagsInput = findViewById(R.id.editTags)

        findViewById<Button>(R.id.buttonAddNote).setOnClickListener {
            addNote()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                database.noteDao().observeNotes().collect { notes ->
                    renderNotes(notes)
                }
            }
        }
    }

    private fun addNote() {
        val title = titleInput.text.toString().trim()
        val content = contentInput.text.toString().trim()
        val tags = tagsInput.text.toString().split(",")

        if (title.isBlank()) {
            titleInput.error = "Введите название"
            return
        }

        lifecycleScope.launch {
            database.noteDao().addNoteWithTags(title, content, tags)
            titleInput.text.clear()
            contentInput.text.clear()
            tagsInput.text.clear()
            Toast.makeText(this@MainActivity, "Заметка сохранена", Toast.LENGTH_SHORT).show()
        }
    }

    private fun renderNotes(notes: List<NoteWithDetails>) {
        notesContainer.removeAllViews()

        if (notes.isEmpty()) {
            val emptyView = TextView(this).apply {
                text = "Пока нет заметок"
                textSize = 16f
                setPadding(0, 16, 0, 16)
            }
            notesContainer.addView(emptyView)
            return
        }

        notes.forEach { item ->
            val view = LayoutInflater.from(this).inflate(R.layout.item_note, notesContainer, false)
            view.findViewById<TextView>(R.id.textNoteTitle).text = item.note.title
            view.findViewById<TextView>(R.id.textNoteContent).text = item.note.content
                .ifBlank { "Без текста" }
            view.findViewById<TextView>(R.id.textNoteTags).text =
                "Теги: " + item.tags.joinToString { it.name }.ifBlank { "нет" }
            view.findViewById<TextView>(R.id.textNoteComments).text = if (item.comments.isEmpty()) {
                "Комментарии: нет"
            } else {
                "Комментарии:\n" + item.comments.joinToString("\n") { "• ${it.text}" }
            }

            val commentInput = view.findViewById<EditText>(R.id.editComment)
            view.findViewById<Button>(R.id.buttonAddComment).setOnClickListener {
                val commentText = commentInput.text.toString().trim()
                if (commentText.isBlank()) {
                    commentInput.error = "Введите комментарий"
                } else {
                    lifecycleScope.launch {
                        database.noteDao().insertComment(
                            Comment(noteId = item.note.id, text = commentText)
                        )
                        Toast.makeText(this@MainActivity, "Комментарий добавлен", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            view.findViewById<Button>(R.id.buttonDeleteNote).setOnClickListener {
                lifecycleScope.launch {
                    database.noteDao().deleteNoteById(item.note.id)
                    Toast.makeText(this@MainActivity, "Заметка удалена", Toast.LENGTH_SHORT).show()
                }
            }

            notesContainer.addView(view)
        }
    }
}
