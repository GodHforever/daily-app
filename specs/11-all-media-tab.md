# 11 - 全部 Tab（媒体网格视图）

## 功能名称
全部 Tab：以媒体为中心的网格浏览视图

## 用户故事
作为用户，我想按时间倒序浏览所有包含媒体的笔记，以照片墙的形式快速回顾。

## 验收标准
- [ ] 仅显示包含媒体附件的笔记（无附件的笔记不出现）
- [ ] 每行 3 个方形缩略图，居中裁剪
- [ ] 缩略图按笔记创建时间倒序排列（最新在前）
- [ ] 同一笔记的多个附件依次排列（按 sortOrder）
- [ ] 每个缩略图上方显示该笔记的日期（格式 `2026/3/30`）
- [ ] 同一笔记的连续缩略图只在第一个上方显示日期，其余不重复
- [ ] 视频缩略图叠加播放图标 ▶
- [ ] GIF 缩略图显示"GIF"角标
- [ ] 点击任意缩略图跳转到该笔记的详情页
- [ ] 列表滚动流畅，支持快速滑动

## 数据流
```
AllMediaScreen 加载
  ↓
AllMediaViewModel 初始化
  ↓
NoteRepository.getNotesWithMedia()
  ↓ 对每条笔记
AttachmentDao.getAttachmentsByNoteId(noteId) → 附件列表
  ↓
展平为 MediaGridItem 列表（按笔记时间倒序，笔记内按 sortOrder）
  ↓
AllMediaUiState 更新
  ↓
LazyVerticalGrid 渲染
```

## 接口契约

### AllMediaViewModel
```kotlin
class AllMediaViewModel(
    private val noteRepository: NoteRepository
) : ViewModel() {

    data class UiState(
        val mediaItems: List<MediaGridItem> = emptyList(),
        val isLoading: Boolean = true
    )

    data class MediaGridItem(
        val noteId: Long,
        val attachment: Attachment,
        val noteDate: String,      // "2026/3/30"
        val showDate: Boolean      // 同笔记内仅第一个为 true
    )

    val uiState: StateFlow<UiState>
}
```

### AllMediaScreen Composable
```kotlin
@Composable
fun AllMediaScreen(
    viewModel: AllMediaViewModel,
    onMediaClick: (Long) -> Unit  // noteId → 跳转详情页
)
```

## 依赖项
- `02-data-model`（Note + Attachment 联合查询）
- Coil（缩略图加载）

## 非功能需求
- 使用 LazyVerticalGrid，仅渲染可见项
- 缩略图使用低分辨率版本（约 200×200dp），减少内存占用
- 快速滑动时取消不可见项的图片加载请求

## Skills 评估
- LazyVerticalGrid 网格布局：低
- 数据展平与分组逻辑：中等
- 图片加载性能优化：中等
- 总体复杂度：中等
