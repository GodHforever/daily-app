package com.memento.app.data.repository

import com.memento.app.data.local.entity.Attachment
import kotlinx.coroutines.flow.Flow

/**
 * 附件仓库接口
 */
interface AttachmentRepository {
    suspend fun insert(attachment: Attachment): Long
    suspend fun insertAll(attachments: List<Attachment>)
    suspend fun delete(attachment: Attachment)
    suspend fun deleteByNoteId(noteId: Long)
    fun getByNoteId(noteId: Long): Flow<List<Attachment>>
    fun getFirstMediaInDateRange(startTime: Long, endTime: Long): Flow<List<Attachment>>
}
