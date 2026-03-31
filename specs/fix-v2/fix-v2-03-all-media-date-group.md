# Fix-V2-03: 全部媒体页面按日期分组

## 功能名称
全部媒体按日期分组显示

## 用户故事
作为用户，我想要在"全部"页面看到按日期分组的媒体缩略图，以便按时间线回顾照片和视频。

## 验收标准
1. 按日期（而非按笔记）分组，每个日期作为一个区块
2. 区块标题显示日期（如 `2026/3/31`）
3. 同一日期内的所有媒体缩略图按笔记创建时间顺序排列（一行三个）
4. 不同日期之间有明显分隔（额外间距）
5. 点击缩略图跳转到媒体预览页（非笔记详情页）

## 数据流
- 输入：所有带附件的笔记
- 处理：按日期（而非noteId）聚合，同日期的多条笔记附件合并
- 输出：按日期分组的媒体网格

## 接口契约
`AllScreen` composable 签名变更：
```kotlin
fun AllScreen(
    onNoteClick: (Long) -> Unit,
    onMediaPreviewClick: (Long, Int) -> Unit  // 新增：点击缩略图进入媒体预览
)
```

## 依赖项
- `AllScreen.kt` — 主要修改文件
- `NavGraph.kt` — 更新AllScreen调用参数
- `TimeUtils.kt` — 日期格式化

## 非功能需求
- 大量媒体时不卡顿（LazyColumn已有）

## 当前问题分析
- 当前按笔记（noteId）分组，而非按日期分组
- 同一天的多条笔记各自独立显示，不符合需求
- 点击缩略图跳转到笔记详情而非媒体预览

## 修改方案
修改 `AllScreen.kt`：
1. `AllMediaViewModel` 中将 `NoteMediaGroup` 改为按日期聚合：
   - `dateLabel` 作为分组key
   - 同日期的多条笔记的附件合并为一个列表
   - 每个附件保留对应的 noteId 以便跳转预览
2. UI中按日期分组渲染，日期标题 + 3列缩略图网格
3. 点击缩略图调用 `onMediaPreviewClick(noteId, indexInNote)` 跳转预览

修改 `NavGraph.kt`：
1. 更新 `AllScreen` 调用，添加 `onMediaPreviewClick` 参数

## Skills评估
无需外部skills。
