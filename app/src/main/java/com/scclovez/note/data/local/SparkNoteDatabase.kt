package com.scclovez.note.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.scclovez.note.data.local.dao.NoteDao
import com.scclovez.note.data.local.dao.TagDao
import com.scclovez.note.data.local.entity.ChecklistItemEntity
import com.scclovez.note.data.local.entity.ImageAttachmentEntity
import com.scclovez.note.data.local.entity.NoteEntity
import com.scclovez.note.data.local.entity.NoteTagCrossRef
import com.scclovez.note.data.local.entity.TagEntity

@Database(
    entities = [
        NoteEntity::class,
        ChecklistItemEntity::class,
        ImageAttachmentEntity::class,
        TagEntity::class,
        NoteTagCrossRef::class
    ],
    version = 1,
    exportSchema = true
)
abstract class SparkNoteDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun tagDao(): TagDao
}
