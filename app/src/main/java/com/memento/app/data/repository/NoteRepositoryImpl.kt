package com.memento.app.data.repository

import com.memento.app.data.local.dao.NoteDao
import com.memento.app.data.local.entity.Note
import com.memento.app.data.local.entity.NoteWithDetails
import kotlinx.coroutines.flow.Flow

/**
 * 笔记仓库实现
 */
class NoteRepositoryImpl(
    private val noteDao: NoteDao
) : NoteRepository {

    override suspend fun insert(note: Note): Long = noteDao.insert(note)

    override suspend fun update(note: Note) = noteDao.update(note)

    override suspend fun delete(note: Note) = noteDao.delete(note)

    override suspend fun getById(id: Long): Note? = noteDao.getById(id)

    override suspend fun getWithDetailsById(id: Long): NoteWithDetails? =
        noteDao.getWithDetailsById(id)

    override fun getAllNotes(): Flow<List<Note>> = noteDao.getAllNotes()

    override fun getAllNotesWithDetails(): Flow<List<NoteWithDetails>> =
        noteDao.getAllNotesWithDetails()

    override fun getNotesByDateRange(startTime: Long, endTime: Long): Flow<List<NoteWithDetails>> =
        noteDao.getNotesByDateRange(startTime, endTime)

    override fun searchNotes(keyword: String): Flow<List<NoteWithDetails>> =
        noteDao.searchNotes(keyword)

    override suspend fun getRandomNotes(count: Int): List<NoteWithDetails> =
        noteDao.getRandomNotes(count)

    override fun getNotesOnThisDay(monthDay: String): Flow<List<NoteWithDetails>> =
        noteDao.getNotesOnThisDay(monthDay)

    override suspend fun getNoteCount(): Int = noteDao.getNoteCount()

    override suspend fun getNotesByIds(noteIds: List<Long>): List<NoteWithDetails> =
        noteDao.getNotesByIds(noteIds)
}
