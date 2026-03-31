# 05 - 卡片展示组件

## 功能名称
笔记卡片展示组件（用于列表/瀑布流视图）

## 用户故事
作为用户，我希望在各个列表视图中以统一的卡片样式预览笔记，能快速浏览时间、文字摘要、媒体缩略图和标签。

## 验收标准

### 时间显示
- [ ] 一般模式：显示完整日期时间，格式 `2026/3/30 周一 21:59`（24小时制）
- [ ] 简略模式：仅显示时间 `21:59`（在日期上下文已明确时使用）
- [ ] 时间显示模式由调用方通过参数控制

### 文字内容
- [ ] 显示笔记文字，最多 3 行，超出部分以省略号截断
- [ ] 无文字时该区域不占位

### 媒体缩略图区域
- [ ] 附件数=1：显示单张缩略图，保持原始宽高比（不裁剪）
- [ ] 附件数=2：一行两列，正方形缩略图（居中裁剪）
- [ ] 附件数>=3：一行三列，正方形缩略图（居中裁剪）
- [ ] 最多显示 9 个缩略图（3行×3列）
- [ ] 附件数>9 时，第 9 个缩略图上覆盖半透明层和 `+N` 文字（N = 总数 - 9）
- [ ] GIF 缩略图显示第一帧，右下角有"GIF"角标
- [ ] 视频缩略图显示第一帧，叠加播放图标 ▶
- [ ] 无附件时该区域不占位

### 标签
- [ ] 以气泡/圆角矩形展示，按添加顺序排列
- [ ] 显示完整路径（如 `工作/项目A`）
- [ ] 无标签时该区域不占位

### 交互
- [ ] 点击卡片进入笔记详情页
- [ ] 点击缩略图打开全屏媒体预览（不进入详情页）

## 数据流
```
父级 Composable（TodayScreen / DayNotesScreen / SearchScreen 等）
  ↓ 传入 NoteCardData 列表 + 时间显示模式
NoteCard Composable
  ↓ 渲染卡片
  ↓ 点击卡片 → onCardClick(noteId) → 导航到详情页
  ↓ 点击缩略图 → onThumbnailClick(attachmentIndex, noteId) → 打开媒体预览
```

## 接口契约

### NoteCardData（展示用数据类）
```kotlin
data class NoteCardData(
    val noteId: Long,
    val createdAt: Long,
    val content: String,
    val attachments: List<AttachmentInfo>,
    val tags: List<TagInfo>
)

data class AttachmentInfo(
    val id: Long,
    val filePath: String,
    val type: AttachmentType
)

data class TagInfo(
    val id: Long,
    val fullPath: String  // "工作/项目A"
)
```

### NoteCard Composable
```kotlin
@Composable
fun NoteCard(
    data: NoteCardData,
    timeDisplayMode: TimeDisplayMode,  // FULL 或 TIME_ONLY
    onCardClick: (Long) -> Unit,
    onThumbnailClick: (attachmentIndex: Int, noteId: Long) -> Unit,
    modifier: Modifier = Modifier
)

enum class TimeDisplayMode {
    FULL,       // "2026/3/30 周一 21:59"
    TIME_ONLY   // "21:59"
}
```

### 缩略图网格 Composable
```kotlin
@Composable
fun ThumbnailGrid(
    attachments: List<AttachmentInfo>,
    maxDisplay: Int = 9,
    onThumbnailClick: (index: Int) -> Unit,
    modifier: Modifier = Modifier
)
```

## 依赖项
- `02-data-model`（Note、Attachment 数据结构）
- Coil（图片/GIF 第一帧加载）

## 非功能需求
- 缩略图使用 Coil 异步加载，带内存+磁盘缓存
- 列表滚动时缩略图加载不卡顿
- 视频首帧提取使用 MediaMetadataRetriever，异步执行并缓存结果
- 卡片布局使用 Material 3 Card 组件

## Skills 评估
- Compose 自定义布局（网格规则）：中等
- Coil 图片加载与缓存：低
- 视频首帧提取：中等
- 总体复杂度：中等
