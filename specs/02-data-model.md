# 02 - 数据模型

## 功能名称
Room 数据库实体、DAO、Database、Repository 定义

## 用户故事
作为用户，我的笔记、标签、附件数据需要可靠地存储在本地数据库中，以便应用的各个功能模块可以统一读写数据。

## 验收标准
- [ ] `Note` 实体包含字段：id(Long, 自增主键)、content(String)、createdAt(Long, 时间戳)、updatedAt(Long, 时间戳)
- [ ] `Tag` 实体包含字段：id(Long, 自增主键)、name(String)、parentId(Long?, 父标签ID，null 表示一级标签)
- [ ] `NoteTagCrossRef` 实体包含字段：noteId(Long)、tagId(Long)，联合主键
- [ ] `Attachment` 实体包含字段：id(Long, 自增主键)、noteId(Long, 外键)、filePath(String)、type(枚举: IMAGE/GIF/VIDEO)、sortOrder(Int)、createdAt(Long)
- [ ] Tag 的 name+parentId 字段上有唯一索引（同一父标签下 name 不可重复）
- [ ] Attachment 的 noteId 字段上有索引
- [ ] Note 的 createdAt 字段上有索引
- [ ] DAO 提供所有必要的 CRUD 方法（见接口契约）
- [ ] Repository 层封装 DAO 调用，所有数据库操作通过 Repository 进行
- [ ] Database 版本号为 1，exportSchema=true
- [ ] 删除 Note 时级联删除关联的 Attachment 和 NoteTagCrossRef

## 数据流
```
UI Layer
  ↓ 调用
ViewModel
  ↓ 调用
NoteRepository / TagRepository
  ↓ 调用
NoteDao / TagDao / AttachmentDao
  ↓ SQL
MementoDatabase (Room)
  ↓
SQLite 文件
```

## 接口契约

### 实体
```kotlin
@Entity(tableName = "notes", indices = [Index("createdAt")])
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val createdAt: Long,   // epoch millis
    val updatedAt: Long    // epoch millis
)

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name", "parentId"], unique = true)]
)
data class Tag(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val parentId: Long? = null
)

@Entity(
    tableName = "note_tag_cross_ref",
    primaryKeys = ["noteId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = Note::class, parentColumns = ["id"], childColumns = ["noteId"], onDelete = CASCADE),
        ForeignKey(entity = Tag::class, parentColumns = ["id"], childColumns = ["tagId"], onDelete = CASCADE)
    ]
)
data class NoteTagCrossRef(
    val noteId: Long,
    val tagId: Long
)

@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(entity = Note::class, parentColumns = ["id"], childColumns = ["noteId"], onDelete = CASCADE)
    ],
    indices = [Index("noteId")]
)
data class Attachment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val filePath: String,
    val type: AttachmentType,  // IMAGE, GIF, VIDEO
    val sortOrder: Int,
    val createdAt: Long
)

enum class AttachmentType { IMAGE, GIF, VIDEO }
```

### NoteDao
```kotlin
@Dao
interface NoteDao {
    @Insert
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Delete
    suspend fun delete(note: Note)

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): Note?

    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun getAllNotes(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE createdAt BETWEEN :startOfDay AND :endOfDay ORDER BY createdAt ASC")
    fun getNotesByDate(startOfDay: Long, endOfDay: Long): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE createdAt BETWEEN :startMillis AND :endMillis ORDER BY createdAt ASC")
    fun getNotesByRange(startMillis: Long, endMillis: Long): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE content LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun searchNotes(query: String): Flow<List<Note>>

    @Query("SELECT * FROM notes ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomNote(): Note?

    @Query("SELECT * FROM notes WHERE strftime('%m-%d', createdAt / 1000, 'unixepoch', 'localtime') = :monthDay AND createdAt NOT BETWEEN :todayStart AND :todayEnd ORDER BY createdAt DESC")
    fun getNotesOnThisDay(monthDay: String, todayStart: Long, todayEnd: Long): Flow<List<Note>>

    @Query("SELECT DISTINCT n.* FROM notes n INNER JOIN attachments a ON n.id = a.noteId ORDER BY n.createdAt DESC")
    fun getNotesWithMedia(): Flow<List<Note>>
}
```

### AttachmentDao
```kotlin
@Dao
interface AttachmentDao {
    @Insert
    suspend fun insert(attachment: Attachment): Long

    @Insert
    suspend fun insertAll(attachments: List<Attachment>)

    @Update
    suspend fun update(attachment: Attachment)

    @Delete
    suspend fun delete(attachment: Attachment)

    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY sortOrder ASC")
    fun getAttachmentsByNoteId(noteId: Long): Flow<List<Attachment>>

    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY sortOrder ASC")
    suspend fun getAttachmentsByNoteIdOnce(noteId: Long): List<Attachment>

    @Query("DELETE FROM attachments WHERE noteId = :noteId")
    suspend fun deleteByNoteId(noteId: Long)
}
```

### TagDao
```kotlin
@Dao
interface TagDao {
    @Insert
    suspend fun insert(tag: Tag): Long

    @Update
    suspend fun update(tag: Tag)

    @Delete
    suspend fun delete(tag: Tag)

    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<Tag>>

    @Query("SELECT * FROM tags WHERE parentId IS NULL ORDER BY name ASC")
    fun getRootTags(): Flow<List<Tag>>

    @Query("SELECT * FROM tags WHERE parentId = :parentId ORDER BY name ASC")
    fun getChildTags(parentId: Long): Flow<List<Tag>>

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getById(id: Long): Tag?

    @Query("SELECT * FROM tags WHERE name = :name AND (parentId IS :parentId OR (:parentId IS NULL AND parentId IS NULL))")
    suspend fun findByNameAndParent(name: String, parentId: Long?): Tag?
}
```

### NoteTagDao
```kotlin
@Dao
interface NoteTagDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(crossRef: NoteTagCrossRef)

    @Delete
    suspend fun delete(crossRef: NoteTagCrossRef)

    @Query("DELETE FROM note_tag_cross_ref WHERE noteId = :noteId")
    suspend fun deleteByNoteId(noteId: Long)

    @Query("SELECT tagId FROM note_tag_cross_ref WHERE noteId = :noteId")
    fun getTagIdsForNote(noteId: Long): Flow<List<Long>>

    @Query("SELECT noteId FROM note_tag_cross_ref WHERE tagId = :tagId")
    fun getNoteIdsForTag(tagId: Long): Flow<List<Long>>

    @Query("SELECT COUNT(*) FROM note_tag_cross_ref WHERE tagId = :tagId")
    fun getNoteCountForTag(tagId: Long): Flow<Int>
}
```

### NoteRepository
```kotlin
class NoteRepository(
    private val noteDao: NoteDao,
    private val attachmentDao: AttachmentDao,
    private val noteTagDao: NoteTagDao
) {
    fun getAllNotes(): Flow<List<Note>>
    fun getNotesByDate(startOfDay: Long, endOfDay: Long): Flow<List<Note>>
    fun getNotesByRange(startMillis: Long, endMillis: Long): Flow<List<Note>>
    fun searchNotes(query: String): Flow<List<Note>>
    suspend fun getRandomNote(): Note?
    fun getNotesOnThisDay(monthDay: String, todayStart: Long, todayEnd: Long): Flow<List<Note>>
    fun getNotesWithMedia(): Flow<List<Note>>
    suspend fun getNoteById(id: Long): Note?
    suspend fun insertNote(note: Note): Long
    suspend fun updateNote(note: Note)
    suspend fun deleteNote(note: Note)  // 级联删除附件文件 + 数据库记录
    fun getAttachmentsForNote(noteId: Long): Flow<List<Attachment>>
    suspend fun getAttachmentsForNoteOnce(noteId: Long): List<Attachment>
    suspend fun addAttachment(attachment: Attachment): Long
    suspend fun deleteAttachment(attachment: Attachment)  // 同时删除文件
    suspend fun updateAttachmentOrder(attachments: List<Attachment>)
    fun getTagIdsForNote(noteId: Long): Flow<List<Long>>
    suspend fun setTagsForNote(noteId: Long, tagIds: List<Long>)
}
```

### TagRepository
```kotlin
class TagRepository(
    private val tagDao: TagDao,
    private val noteTagDao: NoteTagDao
) {
    fun getAllTags(): Flow<List<Tag>>
    fun getRootTags(): Flow<List<Tag>>
    fun getChildTags(parentId: Long): Flow<List<Tag>>
    suspend fun getTagById(id: Long): Tag?
    suspend fun createTagFromPath(path: String): Tag  // "甲/乙/丙" → 创建三级标签，返回叶子标签
    suspend fun updateTag(tag: Tag)
    suspend fun deleteTag(tag: Tag)  // 级联删除子标签 + 移除关联
    fun getNoteCountForTag(tagId: Long): Flow<Int>
    fun getNoteIdsForTag(tagId: Long): Flow<List<Long>>
    suspend fun getTagFullPath(tagId: Long): String  // 递归拼接 "甲/乙/丙"
}
```

### MementoDatabase
```kotlin
@Database(
    entities = [Note::class, Tag::class, NoteTagCrossRef::class, Attachment::class, SearchHistory::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class MementoDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun tagDao(): TagDao
    abstract fun noteTagDao(): NoteTagDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        fun create(context: Context): MementoDatabase
    }
}
```

## 依赖项
- `01-project-skeleton`（项目骨架必须先就绪）

## 非功能需求
- 所有 DAO 查询返回 `Flow` 以支持响应式 UI 更新
- 数据库操作在 IO 协程中执行
- 支持 1000+ 笔记无性能问题
- exportSchema=true 以便数据库版本管理

## Skills 评估
- Room 实体设计与关系建模：中等
- DAO 编写（含复杂查询如那年今日）：中等
- Repository 模式封装：低
- 总体复杂度：中等
