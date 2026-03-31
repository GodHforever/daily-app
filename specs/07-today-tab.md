# 07 - 今日 Tab

## 功能名称
今日 Tab（今日笔记 + 那年今日）

## 用户故事
作为用户，我打开应用后默认看到今天的笔记，同时能回顾历史上同月同日的笔记，按年份分组展示。

## 验收标准

### 今日笔记区块
- [ ] 区块顶部显示今日日期标题，格式 `2026/3/30 周一`
- [ ] 下方列表显示今日所有笔记（卡片样式，时间仅显示 `21:59`）
- [ ] 笔记按创建时间升序排列
- [ ] 无笔记时显示提示文字"暂无今日笔记"

### 那年今日区块
- [ ] 区块标题"那年今日"
- [ ] 按年份分组，年份从大到小排列（最近的在上）
- [ ] 每组标题格式：`2025年 周一`（年份 + 那年当天是星期几）
- [ ] 组内卡片只显示时间（如 `21:59`），不显示日期和星期
- [ ] 无历史笔记时显示提示文字"暂无那年今日的笔记"

### 整体布局
- [ ] 两个区块在同一个可滚动列表中，今日笔记在上，那年今日在下
- [ ] 页面支持下拉刷新

## 数据流
```
TodayScreen 加载
  ↓
TodayViewModel 初始化
  ↓ 并行收集两个 Flow
NoteRepository.getNotesByDate(todayStart, todayEnd) → 今日笔记
NoteRepository.getNotesOnThisDay(monthDay, todayStart, todayEnd) → 历史笔记
  ↓
对历史笔记按年份分组 → Map<Int, List<Note>>
  ↓
为每条笔记加载附件和标签信息 → NoteCardData
  ↓
TodayUiState 更新
  ↓
UI 渲染
```

## 接口契约

### TodayViewModel
```kotlin
class TodayViewModel(
    private val noteRepository: NoteRepository
) : ViewModel() {

    data class UiState(
        val todayDateLabel: String,           // "2026/3/30 周一"
        val todayNotes: List<NoteCardData>,
        val onThisDayGroups: List<YearGroup>,  // 按年份分组
        val isLoading: Boolean = true
    )

    data class YearGroup(
        val year: Int,
        val dayOfWeek: String,  // "周一"
        val notes: List<NoteCardData>
    )

    val uiState: StateFlow<UiState>
}
```

### TodayScreen Composable
```kotlin
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onNoteClick: (Long) -> Unit,
    onThumbnailClick: (attachmentIndex: Int, noteId: Long) -> Unit
)
```

## 依赖项
- `02-data-model`（NoteRepository + 那年今日查询）
- `05-card-display`（NoteCard 组件，TIME_ONLY 模式）

## 非功能需求
- 那年今日查询性能：即使有多年数据也应在 200ms 内返回
- 页面首次加载显示 loading 指示器

## Skills 评估
- Flow 数据合并与分组：中等
- 日期计算（星期几、同月同日判断）：中等
- LazyColumn 分段列表：低
- 总体复杂度：中等
