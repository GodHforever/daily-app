# 08 - 视图 Tab（月视图 + 年视图）

## 功能名称
视图 Tab：月视图和年视图

## 用户故事
- 作为用户，我想通过月历查看每天的笔记概况，点击某天查看当天的笔记列表。
- 作为用户，我想纵览一整年的笔记分布，快速定位到任意一天。

## 验收标准

### 视图切换
- [ ] 顶部分段控件（SegmentedButton）切换月视图/年视图
- [ ] 默认显示月视图
- [ ] 切换时保留各视图的状态

### 月视图
- [ ] 上半部分为月历网格，周一为第一列
- [ ] 月历标题显示当前年月（如 `2026年3月`）
- [ ] 每个日期格子内显示该日所有笔记中按时间排序的第一张媒体缩略图
- [ ] 无媒体的日期格子显示空白或占位符
- [ ] 今天的日期格子有视觉标记（边框/背景色）
- [ ] 左右滑动切换上/下月
- [ ] 提供年份/月份快速选择器（下拉或滚轮）
- [ ] 点击某天，下半部分展示该日所有笔记卡片列表
- [ ] 卡片内时间仅显示 `21:59`（日期已在上方标题显示）
- [ ] 下半部分顶部显示所选日期标题（如 `2026/3/30 周一`）

### 年视图
- [ ] 展示一整年 12 个月的月历，长滚动布局
- [ ] 一屏约显示 3-4 个月
- [ ] 每个日期格子内同样显示第一张媒体缩略图
- [ ] 滚动到顶部继续上滑切换到上一年
- [ ] 滚动到底部继续下滑切换到下一年
- [ ] 年份标题（如 `2026`）在滚动时吸顶显示
- [ ] 点击某天跳转到独立的日笔记列表页（DayNotesScreen）

## 数据流

### 月视图
```
CalendarViewModel 加载当前月数据
  ↓
NoteRepository.getNotesByRange(monthStart, monthEnd)
  ↓
按日期分组 → Map<Int, List<Note>>  (day -> notes)
  ↓
对每天的笔记按时间排序，取第一张媒体附件路径
  ↓
MonthViewUiState 更新 → 月历渲染

用户点击某天
  ↓
NoteRepository.getNotesByDate(dayStart, dayEnd)
  ↓
加载该日笔记的附件和标签 → NoteCardData
  ↓
selectedDayNotes 更新 → 下半部分卡片列表渲染
```

### 年视图
```
CalendarViewModel 加载当前年数据
  ↓
NoteRepository.getNotesByRange(yearStart, yearEnd)
  ↓
按月按日分组 → Map<Int, Map<Int, String?>>  (month -> (day -> 缩略图))
  ↓
YearViewUiState 更新 → 渲染 12 个月历网格
```

## 接口契约

### CalendarViewModel
```kotlin
class CalendarViewModel(
    private val noteRepository: NoteRepository
) : ViewModel() {

    data class MonthViewState(
        val year: Int,
        val month: Int,
        val dayThumbnails: Map<Int, String?>,  // day -> 第一张媒体缩略图路径
        val selectedDay: Int? = null,
        val selectedDayNotes: List<NoteCardData> = emptyList(),
        val selectedDayLabel: String = ""     // "2026/3/30 周一"
    )

    data class YearViewState(
        val year: Int,
        val monthThumbnails: Map<Int, Map<Int, String?>>  // month -> (day -> 缩略图路径)
    )

    val monthViewState: StateFlow<MonthViewState>
    val yearViewState: StateFlow<YearViewState>

    fun navigateMonth(delta: Int)       // +1 下月, -1 上月
    fun selectDay(day: Int)
    fun setYearMonth(year: Int, month: Int)
    fun navigateYear(delta: Int)        // +1 下年, -1 上年
}
```

### 月历网格组件
```kotlin
@Composable
fun MonthCalendarGrid(
    year: Int,
    month: Int,
    dayThumbnails: Map<Int, String?>,
    selectedDay: Int?,
    todayDay: Int?,    // 如果是当前月，标记今天
    onDayClick: (Int) -> Unit,
    modifier: Modifier = Modifier
)
```

### DayNotesScreen（独立页面，年视图点击跳转）
```kotlin
@Composable
fun DayNotesScreen(
    dateMillis: Long,
    onNoteClick: (Long) -> Unit,
    onThumbnailClick: (attachmentIndex: Int, noteId: Long) -> Unit,
    onBack: () -> Unit
)
```

## 依赖项
- `02-data-model`（按日期范围查询笔记、附件）
- `05-card-display`（NoteCard 组件，TIME_ONLY 模式）
- `03-navigation`（DayNotesScreen 路由）

## 非功能需求
- 月历格子内缩略图尺寸小，使用低分辨率缩略图以节省内存
- 年视图使用 LazyColumn，仅渲染可见月份的缩略图
- 左右滑动月份切换时预加载相邻月数据
- 年份切换动画流畅

## Skills 评估
- 自定义月历网格布局：高
- 年视图长滚动 + 年份衔接滚动：高
- 缩略图批量加载优化：中等
- 手势交互（滑动切换月份）：中等
- 总体复杂度：高
