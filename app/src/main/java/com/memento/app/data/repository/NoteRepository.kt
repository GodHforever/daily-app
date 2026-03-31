package com.memento.app.data.repository

import com.memento.app.data.local.entity.Note
import com.memento.app.data.local.entity.NoteWithDetails
import kotlinx.coroutines.flow.Flow

/**
 * 笔记仓库接口
 */
interface NoteRepository {
    suspend fun insert(note: Note): Long
    suspend fun update(note: Note)
    suspend fun delete(note: Note)
    suspend fun getById(id: Long): Note?
    suspend fun getWithDetailsById(id: Long): NoteWithDetails?
    fun getAllNotes(): Flow<List<Note>>
    fun getAllNotesWithDetails(): Flow<List<NoteWithDetails>>
    fun getNotesByDateRange(startTime: Long, endTime: Long): Flow<List<NoteWithDetails>>
    fun searchNotes(keyword: String): Flow<List<NoteWithDetails>>
    suspend fun getRandomNotes(count: Int): List<NoteWithDetails>
    fun getNotesOnThisDay(monthDay: String): Flow<List<NoteWithDetails>>
    suspend fun getNoteCount(): Int
    suspend fun getNotesByIds(noteIds: List<Long>): List<NoteWithDetails>
}
