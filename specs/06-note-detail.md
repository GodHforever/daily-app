# 06 - 笔记详情页

## 功能名称
笔记详情页（全内容展示、媒体预览、编辑入口）

## 用户故事
作为用户，我想查看一条笔记的完整内容，包括所有媒体附件，并可以全屏预览图片/视频、保存到相册、进入编辑或删除笔记。

## 验收标准

### 内容展示
- [ ] 第一行显示日期：`2026年3月30日 周一`（较大字号，靠左）
- [ ] 第二行显示时间：`21:59`（较小字号，半透明，靠左）
- [ ] 显示完整文字内容（不截断）
- [ ] 标签以气泡形式展示（同卡片组件）

### 媒体区域
- [ ] 排版规则与卡片缩略图完全一致（1列/2列/3列规则）
- [ ] 无数量上限，显示所有附件（不折叠为 +N）
- [ ] GIF 角标和视频播放图标规则同卡片组件

### 媒体预览
- [ ] 点击任意缩略图打开全屏预览
- [ ] 图片预览支持双指缩放（pinch-to-zoom）
- [ ] 预览界面支持左右滑动切换同笔记的其他附件
- [ ] 视频预览使用 ExoPlayer 播放
- [ ] 预览界面提供"保存到相册"按钮
- [ ] 保存到相册：Android 13+ 使用 MediaStore API，低版本请求 WRITE_EXTERNAL_STORAGE

### 操作按钮
- [ ] "编辑"按钮：点击后导航到编辑页面，保存后返回详情页刷新内容
- [ ] "删除"按钮：点击后弹出二次确认对话框，确认后删除并导航回列表

## 数据流

### 加载详情
```
NoteDetailScreen 接收 noteId 参数
  ↓
NoteDetailViewModel.loadNote(noteId)
  ↓
NoteRepository.getNoteById(noteId)
AttachmentDao.getAttachmentsByNoteId(noteId)
NoteTagDao.getTagIdsForNote(noteId) → TagDao.getById() × N → 组合 TagInfo
  ↓
组合为 NoteDetailUiState
  ↓
UI 渲染
```

### 保存到相册
```
用户点击"保存到相册"
  ↓
检查权限（Android 13+ 无需权限 / 低版本请求 WRITE_EXTERNAL_STORAGE）
  ↓
通过 MediaStore API 将文件复制到公共媒体目录
  ↓
显示 Toast 提示"已保存到相册"
```

## 接口契约

### NoteDetailViewModel
```kotlin
class NoteDetailViewModel(
    private val noteRepository: NoteRepository,
    private val tagRepository: TagRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    data class UiState(
        val note: Note? = null,
        val attachments: List<Attachment> = emptyList(),
        val tags: List<TagInfo> = emptyList(),
        val isLoading: Boolean = true
    )

    val uiState: StateFlow<UiState>

    sealed class Event {
        object DeleteSuccess : Event()
        data class SaveToGallerySuccess(val fileName: String) : Event()
        data class Error(val message: String) : Event()
    }
    val events: SharedFlow<Event>

    fun deleteNote()
    fun saveToGallery(context: Context, attachment: Attachment)
}
```

### 全屏媒体预览 Composable
```kotlin
@Composable
fun MediaPreviewScreen(
    attachments: List<Attachment>,
    initialIndex: Int,
    onSaveToGallery: (Attachment) -> Unit,
    onDismiss: () -> Unit
)
```

## 依赖项
- `02-data-model`（数据层）
- `05-card-display`（复用缩略图网格组件，但 maxDisplay=Int.MAX_VALUE）
- `04-note-crud`（编辑页面导航）
- Coil（图片加载与缩放）
- Media3 ExoPlayer（视频播放）

## 非功能需求
- 图片缩放流畅，支持双指缩放和双击缩放
- 视频播放支持暂停/继续、进度条
- 保存到相册操作在后台线程执行

## Skills 评估
- 手势缩放图片查看器：高
- ExoPlayer 视频播放集成：中等
- MediaStore API 保存文件：中等
- 权限请求处理：低
- 总体复杂度：高
