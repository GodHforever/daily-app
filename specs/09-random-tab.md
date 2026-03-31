# 09 - 随机 Tab

## 功能名称
随机 Tab：随机抽取笔记展示

## 用户故事
作为用户，我想随机回顾一条历史笔记，体验"重逢"的惊喜感，也可以一键跳转到该笔记所在日期的全部笔记。

## 验收标准
- [ ] 进入随机 Tab 时自动抽取一条笔记展示
- [ ] 笔记以全屏卡片形式展示（包含完整日期时间、文字、媒体缩略图、标签）
- [ ] 提供"换一个"按钮，点击立即随机抽取另一条笔记（简单随机，允许重复）
- [ ] 提供"查看当日全部笔记"按钮，点击跳转到该笔记所在日期的 DayNotesScreen
- [ ] 点击卡片进入笔记详情页
- [ ] 笔记库为空时显示居中提示文字"暂无笔记"
- [ ] "换一个"时有简单的切换动画（如淡入淡出）

## 数据流
```
RandomScreen 首次加载 / 用户点击"换一个"
  ↓
RandomViewModel.loadRandomNote()
  ↓
NoteRepository.getRandomNote()  // SQL: ORDER BY RANDOM() LIMIT 1
  ↓
加载该笔记的附件和标签信息 → NoteCardData
  ↓
RandomUiState 更新
  ↓
UI 渲染
```

## 接口契约

### RandomViewModel
```kotlin
class RandomViewModel(
    private val noteRepository: NoteRepository
) : ViewModel() {

    data class UiState(
        val noteCard: NoteCardData? = null,
        val isEmpty: Boolean = false,
        val isLoading: Boolean = true
    )

    val uiState: StateFlow<UiState>

    fun loadRandomNote()  // 首次加载 + "换一个"
}
```

### RandomScreen Composable
```kotlin
@Composable
fun RandomScreen(
    viewModel: RandomViewModel,
    onNoteClick: (Long) -> Unit,
    onViewDayNotes: (Long) -> Unit,   // dateMillis → 跳转 DayNotesScreen
    onThumbnailClick: (attachmentIndex: Int, noteId: Long) -> Unit
)
```

## 依赖项
- `02-data-model`（NoteRepository.getRandomNote）
- `05-card-display`（NoteCard 组件，FULL 模式）
- `03-navigation`（DayNotesScreen 路由）

## 非功能需求
- 随机抽取响应时间 < 100ms
- 切换动画时长 300ms 以内

## Skills 评估
- 随机查询：低
- Compose 动画：低
- 总体复杂度：低
