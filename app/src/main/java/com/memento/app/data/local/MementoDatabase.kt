package com.memento.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.memento.app.data.local.dao.AttachmentDao
import com.memento.app.data.local.dao.NoteDao
import com.memento.app.data.local.dao.SearchHistoryDao
import com.memento.app.data.local.dao.TagDao
import com.memento.app.data.local.entity.Attachment
import com.memento.app.data.local.entity.Note
import com.memento.app.data.local.entity.NoteTagCrossRef
import com.memento.app.data.local.entity.SearchHistory
import com.memento.app.data.local.entity.Tag

/**
 * Room 数据库，包含所有实体表
 */
@Database(
    entities = [
        Note::class,
        Attachment::class,
        Tag::class,
        NoteTagCrossRef::class,
        SearchHistory::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MementoDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun tagDao(): TagDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: MementoDatabase? = null

        fun getInstance(context: Context): MementoDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MementoDatabase::class.java,
                    "memento_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }

        fun closeDatabase() {
            synchronized(this) {
                INSTANCE?.apply {
                    if (isOpen) {
                        try {
                            openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
                        } catch (_: Exception) {}
                        close()
                    }
                }
                INSTANCE = null
            }
        }
    }
}
