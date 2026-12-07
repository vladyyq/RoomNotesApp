package com.example.roomnotes.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class NoteDao {
    @Insert
    abstract suspend fun insertNote(note: Note): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertTag(tag: Tag): Long

    @Query("SELECT id FROM tags WHERE name = :name LIMIT 1")
    abstract suspend fun findTagIdByName(name: String): Long?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertNoteTagCrossRef(crossRef: NoteTagCrossRef)

    @Insert
    abstract suspend fun insertComment(comment: Comment): Long

    @Query("DELETE FROM notes WHERE id = :noteId")
    abstract suspend fun deleteNoteById(noteId: Long)

    @Transaction
    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    abstract fun observeNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    open suspend fun addNoteWithTags(title: String, content: String, tagNames: List<String>): Long {
        val noteId = insertNote(Note(title = title, content = content))
        val normalizedTags = tagNames
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()

        normalizedTags.forEach { tagName ->
            insertTag(Tag(name = tagName))
            val tagId = findTagIdByName(tagName)
            if (tagId != null) {
                insertNoteTagCrossRef(NoteTagCrossRef(noteId = noteId, tagId = tagId))
            }
        }
        return noteId
    }
}
