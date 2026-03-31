# 04 - 笔记 CRUD

## 功能名称
笔记的创建、编辑、删除与媒体附件管理

## 用户故事
- 作为用户，我想快速添加一条笔记（文字+图片/视频+标签），时间自动填充为当前时刻。
- 作为用户，我想编辑已有笔记的所有字段（时间、文字、附件、标签）。
- 作为用户，我想删除笔记，但系统应先让我确认以防误删。

## 验收标准

### 添加笔记
- [ ] 点击 FAB 进入笔记编辑页面，时间自动填充为当前日期时间
- [ ] 文字输入框支持多行文本
- [ ] 可从本地相册选取图片、GIF、视频，也可调用相机拍照/录像
- [ ] 添加的附件显示为可排序列表，支持拖拽调整顺序
- [ ] 可删除单个附件（无需二次确认）
- [ ] 可添加多个标签，支持从已有标签列表选择
- [ ] 标签输入支持斜线分隔自动创建层级（如 `甲/乙/丙` 创建三级标签）
- [ ] 保存后笔记出现在对应日期的列表中
- [ ] 保存时附件文件复制到应用私有目录

### 编辑笔记
- [ ] 从详情页点击"编辑"按钮进入编辑模式
- [ ] 时间可修改（通过日期选择器+时间选择器）
- [ ] 修改时间后，笔记在列表/视图中按新时间排序
- [ ] 文字、附件、标签均可修改
- [ ] 新增附件追加到列表末尾
- [ ] 标签修改后关联关系同步更新
- [ ] 保存后返回详情页，展示更新后的内容

### 删除笔记
- [ ] 提供删除按钮
- [ ] 点击删除后弹出二次确认对话框（"确定要删除这条笔记吗？"）
- [ ] 确认后删除笔记、关联附件文件和数据库记录
- [ ] 取消后不做任何操作

## 数据流

### 添加笔记
```
用户填写表单 → 点击保存
  ↓
NoteEditViewModel.saveNote()
  ↓
NoteRepository.insertNote(note) → 返回 noteId
  ↓
NoteRepository.addAttachment(attachment) × N  // 每个附件
  ↓
NoteRepository.setTagsForNote(noteId, tagIds)
  ↓
导航回上一页
```

### 编辑笔记
```
用户进入编辑页 → NoteEditViewModel 加载现有数据
  ↓
NoteRepository.getNoteById(id) + getAttachmentsForNote(id) + getTagIdsForNote(id)
  ↓
用户修改 → 点击保存
  ↓
NoteRepository.updateNote(note)
  ↓
NoteRepository.deleteAttachment() / addAttachment() // 处理附件变更
  ↓
NoteRepository.setTagsForNote(noteId, tagIds)
  ↓
导航回详情页
```

### 删除笔记
```
用户点击删除 → 弹出确认对话框
  ↓ 用户确认
NoteDetailViewModel.deleteNote()
  ↓
NoteRepository.deleteNote(note)  // 级联删除数据库记录 + 物理文件
  ↓
导航回列表页
```

## 接口契约

### NoteEditViewModel
```kotlin
class NoteEditViewModel(
    private val noteRepository: NoteRepository,
    private val tagRepository: TagRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    data class UiState(
        val noteId: Long = 0,        // 0 = 新建
        val dateTime: Long = System.currentTimeMillis(),
        val content: String = "",
        val attachments: List<AttachmentItem> = emptyList(),
        val selectedTagIds: List<Long> = emptyList(),
        val availableTags: List<Tag> = emptyList(),
        val isSaving: Boolean = false,
        val isLoading: Boolean = false
    )

    data class AttachmentItem(
        val id: Long = 0,
        val uri: Uri,
        val type: AttachmentType,
        val isNew: Boolean = true  // 区分新增和已有
    )

    val uiState: StateFlow<UiState>

    sealed class Event {
        object SaveSuccess : Event()
        data class Error(val message: String) : Event()
    }
    val events: SharedFlow<Event>

    fun updateContent(content: String)
    fun updateDateTime(millis: Long)
    fun addAttachments(uris: List<Uri>)
    fun removeAttachment(index: Int)
    fun moveAttachment(from: Int, to: Int)
    fun toggleTag(tagId: Long)
    fun createAndAddTag(path: String)  // 支持 "甲/乙/丙" 格式
    fun save()
}
```

### 删除确认对话框
```kotlin
@Composable
fun DeleteConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
)
```

## 依赖项
- `02-data-model`（Note、Attachment、Tag 实体和 Repository）
- `03-navigation`（路由定义和导航）

## 非功能需求
- 附件文件保存到 `app 内部存储/attachments/` 目录，以 UUID 命名防止冲突
- 保存操作在后台线程执行，UI 显示 loading 状态
- 删除笔记时同步删除物理附件文件
- 使用 Timber 记录关键操作日志（创建/更新/删除）

## Skills 评估
- 文件 IO 和 ContentResolver 操作：中等
- 相机/相册 Intent 调用：中等
- 日期时间选择器集成：低
- 拖拽排序列表：中等
- 标签路径解析逻辑：中等
- 总体复杂度：高
