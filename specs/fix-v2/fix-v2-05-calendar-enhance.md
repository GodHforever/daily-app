# Fix-V2-05: 月视图功能完善

## 功能名称
月视图增强 + 年视图实现

## 用户故事
作为用户，我想要月历格子里显示当日笔记的缩略图、支持滑动切换月份、能快速选择年/月，并能以年视图纵览全年，以便按时间线浏览和导航笔记。

## 验收标准
1. 月历格子里显示该日所有笔记中第一张图片/视频的方形缩略图
2. 支持左右滑动月历区域切换月份
3. 上月/下月箭头按钮可用（已实现，确认正常）
4. 提供年份/月份选择器（点击标题弹出选择器）
5. 实现年视图（12个月的小月历，可上下滚动跨年，点击某天跳转到当日笔记列表）

## 数据流
- 月视图：加载当月所有笔记 → 提取每日第一个附件 → 在格子中显示缩略图
- 年视图：加载全年数据 → 12个mini月历 → 有笔记的日期标记
- 月份选择：点击标题 → 弹出年月选择器 → 跳转到目标月

## 接口契约

### CalendarScreen 参数新增
```kotlin
fun CalendarScreen(
    onNoteClick: (Long) -> Unit,
    onThumbnailClick: (Long, Int) -> Unit,
    onDayClick: (Long) -> Unit  // 新增：点击某天跳转到日笔记
)
```

### AttachmentDao 新增查询
```kotlin
@Query("""
    SELECT a.* FROM attachments a
    INNER JOIN notes n ON a.noteId = n.id
    WHERE n.createdAt >= :startTime AND n.createdAt < :endTime
    AND a.sortOrder = 0
    ORDER BY n.createdAt ASC
""")
suspend fun getFirstAttachmentPerNoteInRange(startTime: Long, endTime: Long): List<Attachment>
```

## 依赖项
- `CalendarScreen.kt` — 主要修改
- `CalendarViewModel` — 数据加载逻辑
- `AttachmentDao.kt` — 新增查询
- `AttachmentRepository.kt` / `AttachmentRepositoryImpl.kt` — 仓库层
- `NavGraph.kt` — 添加年视图路由

## 非功能需求
- 月历切换流畅
- 缩略图异步加载不阻塞UI
- 年视图滚动性能良好

## 当前问题分析
1. 月历格子只显示日期数字和小圆点，不显示缩略图
2. 没有滑动手势切换月份
3. 箭头按钮已实现且 `navigateMonth()` 逻辑正确
4. 没有年月选择器
5. 年视图完全未实现

## 修改方案

### 1. 月历格子显示缩略图
- `CalendarViewModel` 中加载当月每日的第一个附件
- 新增 `dayThumbnails: Map<Int, String>` 到 `CalendarUiState`（日 → 文件路径）
- 格子渲染时如果有缩略图则显示 `AsyncImage`，否则显示日期数字

### 2. 月历左右滑动
- 使用 `HorizontalPager` 包装月历网格，支持左右滑动
- 或使用 `detectHorizontalDragGestures` 在拖动结束时判断方向调用 `navigateMonth()`

### 3. 年月选择器
- 点击 TopAppBar 标题（"2026年 3月"）弹出对话框
- 对话框包含年份 NumberPicker + 月份 Grid
- 选择后调用新增的 `navigateToMonth(year, month)` 方法

### 4. 年视图
- 新增 `YearViewScreen.kt`
- 12个mini月历 LazyColumn 布局
- 每个mini月历为简化的7列网格，有笔记的日期显示标记
- 添加 Screen.YearView 路由
- CalendarScreen 标题栏增加切换到年视图的按钮

## Skills评估
无需外部skills。
