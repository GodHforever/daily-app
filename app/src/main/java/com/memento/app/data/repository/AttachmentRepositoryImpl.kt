package com.memento.app.data.repository

import com.memento.app.data.local.dao.AttachmentDao
import com.memento.app.data.local.entity.Attachment
import kotlinx.coroutines.flow.Flow

/**
 * 附件仓库实现
 */
class AttachmentRepositoryImpl(
    private val attachmentDao: AttachmentDao
) : AttachmentRepository {

    override suspend fun insert(attachment: Attachment): Long = attachmentDao.insert(attachment)

    override suspend fun insertAll(attachments: List<Attachment>) =
        attachmentDao.insertAll(attachments)

    override suspend fun delete(attachment: Attachment) = attachmentDao.delete(attachment)

    override suspend fun deleteByNoteId(noteId: Long) = attachmentDao.deleteByNoteId(noteId)

    override fun getByNoteId(noteId: Long): Flow<List<Attachment>> =
        attachmentDao.getByNoteId(noteId)

    override fun getFirstMediaInDateRange(
        startTime: Long,
        endTime: Long
    ): Flow<List<Attachment>> = attachmentDao.getFirstMediaInDateRange(startTime, endTime)
}
