# Fix-V3: 第三版问题修复规格文档

---

## 1. 图片预览无法左右滑动切换

### 功能名称
修复全屏预览图片的左右滑动切换

### 用户故事
作为用户，我想要在全屏预览模式下通过左右滑动切换同一笔记的媒体。

### 验收标准
1. 未缩放（scale==1f）时，左右滑动可切换媒体
2. 已缩放（scale>1f）时，拖动平移图片而非切换页面
3. 双击缩放功能正常
4. 单击退出功能正常

### 根因
`ZoomableImage` 的 `.transformable()` 在 `scale==1f` 时仍然消费所有水平拖动事件，导致 `HorizontalPager` 永远无法接收到滑动手势。

### 修改方案
修改 `MediaPreviewScreen.kt` 的 `ZoomableImage`：
- 仅在 `scale > 1f` 时启用 `.transformable()` 修饰符
- `scale == 1f` 时不挂载 transformable，让 HorizontalPager 正常接收滑动

---

## 2. 视频缩略图空白

### 功能名称
修复视频缩略图生成与显示

### 用户故事
作为用户，我想要添加视频后看到视频第一帧的缩略图。

### 验收标准
1. 视频附件在卡片、详情页中显示第一帧缩略图
2. 视频文件正确保存到应用目录
3. 全屏预览页可播放视频

### 根因
`MementoApplication.kt` 的 Coil `ImageLoader` 只注册了 `GifDecoder`/`ImageDecoderDecoder`，**未注册 `VideoFrameDecoder`**。Coil 的 `coil-video` 模块需要显式添加 `VideoFrameDecoder.Factory()` 才能从视频文件中提取帧作为缩略图。

### 修改方案
修改 `MementoApplication.kt`：
- 在 ImageLoader 的 components 中添加 `coil.decode.VideoFrameDecoder.Factory()`

---

## 3. 标签功能闪退

### 功能名称
修复标签导航闪退

### 用户故事
作为用户，我想要点击标签后能正常进入标签笔记列表而不闪退。

### 验收标准
1. 点击任意标签（包括含 `/` 的多层级标签如 `工作/项目A`）不闪退
2. 正确跳转到标签笔记列表页
3. 标签笔记列表显示正确的笔记

### 根因
`Screen.TagNotes.createRoute(tagId, tagName)` 生成路由 `tag_notes/$tagId/$tagName`。当 `tagName` 为多层级标签如 `工作/项目A` 时，路由变为 `tag_notes/1/工作/项目A`。NavController 将 `/` 视为路径分隔符，导致路由不匹配，抛出异常崩溃。

### 修改方案
修改 `Screen.kt`：
- `TagNotes.createRoute()` 中对 `tagName` 进行 URL 编码：`Uri.encode(tagName)`

修改 `NavGraph.kt`：
- 读取 `tagName` 参数后进行 URL 解码：`Uri.decode(tagName)`

---

## 4. 月视图逻辑与交互问题

### 功能名称
修复月视图缩略图排序、滑动手势、年视图显示

### 用户故事
作为用户，我想要月历格子显示最早笔记的缩略图，能滑动切换月份，年视图无多余框。

### 验收标准
1. 月历格子显示该日最早笔记的第一张缩略图
2. 左右滑动可切换月份
3. 箭头按钮可正常切换月份
4. 年视图无多余小框/占位符

### 根因
1. `AttachmentDao.getFirstMediaInDateRange()` SQL 使用 `ORDER BY n.createdAt DESC`，取的是最晚笔记。应改为 `ASC`。
2. `CalendarViewModel.loadMonth()` 缩略图加载逻辑中，`if (day !in thumbMap)` 确保每天只取第一个找到的附件，但由于 SQL 结果按 DESC 排列，第一个找到的是最晚笔记的附件。
3. 月视图的 `detectHorizontalDragGestures` 中 `dragAmount` 使用 `remember { mutableFloatStateOf(0f) }` 没有随 month/year 变化重置，可能在快速切换时出现状态残留。
4. 年视图中空日期格子（day < 1 或 day > daysInMonth）仍然渲染了一个有 `aspectRatio(1f)` 的 Box，但没有内容，可能因主题背景色导致显示为"小框"。

### 修改方案
1. `AttachmentDao.kt`：`getFirstMediaInDateRange` SQL 改为 `ORDER BY n.createdAt ASC`
2. `CalendarScreen.kt` MonthView：给 `dragAmount` 添加 key 使其随 month 变化重置
3. `CalendarScreen.kt` YearView：空日期格子不渲染可见边框/背景

---

## Skills评估
无需外部 skills。所有修复为内部代码修改。

## 依赖项
无新增依赖。

## 非功能需求
- 兼容 Android 16（设备2的系统版本）
- compileSdk=34, targetSdk=35 保持不变
