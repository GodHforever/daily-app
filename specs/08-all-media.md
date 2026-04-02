# 08 - 全部媒体

## AllScreen
- 仅显示有附件的笔记
- 按日期分组，日期标题格式 `yyyy/M/d`

### 排序规则
1. 日期分组按 `note.createdAt` 倒序 (最新在上)
2. 同一日期内笔记按 `createdAt` 倒序
3. 同一笔记内附件按 `sortOrder` 升序

### 布局
- LazyColumn → 每组: 日期标题 + FlowRow (maxItemsInEachRow=3)
- 每个缩略图: 方形 (aspectRatio=1f)，圆角裁剪
- AsyncImage + ContentScale.Crop
- 视频: 半透明黑色遮罩 + "▶" 符号
- GIF: 右下角 "GIF" 标签

### 交互
- 点击缩略图 → MediaPreviewScreen (noteId + indexInNote)
