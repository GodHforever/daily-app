# 10 - 标签 Tab

## 功能名称
标签 Tab：标签树形管理与标签笔记列表

## 用户故事
- 作为用户，我想浏览所有标签的层级结构，了解每个标签下有多少笔记。
- 作为用户，我想新建、重命名、删除标签，通过斜线分隔创建多级标签。
- 作为用户，我想点击某个标签查看该标签下的所有笔记。

## 验收标准

### 标签树形展示
- [ ] 显示所有标签的树形结构（最多三级：一级 → 二级 → 三级）
- [ ] 一级标签直接展示，二级标签缩进一层，三级标签缩进两层
- [ ] 每个标签旁显示关联笔记数量（如 `工作 (12)`）
- [ ] 父标签可折叠/展开子标签
- [ ] 标签按名称字母顺序排列

### 标签管理
- [ ] "新建标签"按钮打开输入对话框
- [ ] 输入 `甲/乙/丙` 自动创建三级标签层级（若中间层级不存在则自动创建）
- [ ] 输入 `a/b` 创建二级标签
- [ ] 输入无斜线文字创建一级标签
- [ ] 长按标签弹出菜单：重命名、删除
- [ ] 重命名支持修改斜线路径（改变层级关系）
- [ ] 重命名后所有关联笔记自动更新
- [ ] 删除标签需二次确认对话框
- [ ] 删除标签后从所有笔记中移除该标签关联
- [ ] 删除父标签时同时删除其所有子标签

### 标签笔记列表
- [ ] 点击某个标签跳转到 TagNotesScreen
- [ ] 标题显示标签完整路径（如 `工作/项目A`）
- [ ] 列表显示所有带有该标签的笔记卡片（FULL 时间模式）
- [ ] 每个卡片右上角有"跳转"按钮
- [ ] 点击"跳转"按钮导航到该笔记所在日期的 DayNotesScreen

## 数据流

### 加载标签树
```
TagsScreen 加载
  ↓
TagsViewModel 初始化
  ↓
TagRepository.getRootTags() → 一级标签列表
  ↓ 对每个一级标签
TagRepository.getChildTags(parentId) → 二级标签
  ↓ 对每个二级标签
TagRepository.getChildTags(parentId) → 三级标签
  ↓ 对每个标签
NoteTagDao.getNoteCountForTag(tagId) → 笔记数量
  ↓
构建 TagTreeNode 树形结构
  ↓
UI 渲染
```

### 创建标签
```
用户输入 "甲/乙/丙"
  ↓
TagsViewModel.createTag(path)
  ↓
TagRepository.createTagFromPath("甲/乙/丙")
  ↓
解析: ["甲", "乙", "丙"]
  ↓
查找或创建"甲" (parentId=null) → tagId1
查找或创建"乙" (parentId=tagId1) → tagId2
创建"丙" (parentId=tagId2) → tagId3
  ↓
标签树 Flow 自动更新 UI
```

### 查看标签笔记
```
用户点击标签
  ↓ 导航到 TagNotesScreen(tagId)
TagNotesViewModel 加载
  ↓
NoteTagDao.getNoteIdsForTag(tagId) → noteIds
  ↓
NoteRepository.getNoteById(id) × N + 附件 + 标签 → NoteCardData
  ↓
TagNotesUiState 更新
  ↓
UI 渲染笔记卡片列表
```

## 接口契约

### TagsViewModel
```kotlin
class TagsViewModel(
    private val tagRepository: TagRepository,
    private val noteRepository: NoteRepository
) : ViewModel() {

    data class UiState(
        val tagTree: List<TagTreeNode> = emptyList(),
        val isLoading: Boolean = true
    )

    data class TagTreeNode(
        val tag: Tag,
        val fullPath: String,       // "甲/乙/丙"
        val noteCount: Int,
        val children: List<TagTreeNode>,
        val isExpanded: Boolean = true,
        val level: Int              // 0, 1, 2
    )

    val uiState: StateFlow<UiState>

    fun createTag(path: String)
    fun renameTag(tagId: Long, newPath: String)
    fun deleteTag(tagId: Long)
    fun toggleExpand(tagId: Long)
}
```

### TagNotesViewModel
```kotlin
class TagNotesViewModel(
    private val tagRepository: TagRepository,
    private val noteRepository: NoteRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    data class UiState(
        val tagPath: String = "",
        val notes: List<NoteCardData> = emptyList(),
        val isLoading: Boolean = true
    )

    val uiState: StateFlow<UiState>
}
```

### TagNotesScreen Composable
```kotlin
@Composable
fun TagNotesScreen(
    viewModel: TagNotesViewModel,
    onNoteClick: (Long) -> Unit,
    onJumpToDay: (Long) -> Unit,     // dateMillis — 卡片右上角"跳转"按钮
    onThumbnailClick: (attachmentIndex: Int, noteId: Long) -> Unit,
    onBack: () -> Unit
)
```

## 依赖项
- `02-data-model`（TagRepository、NoteTagDao）
- `05-card-display`（NoteCard 组件）
- `03-navigation`（TagNotesScreen、DayNotesScreen 路由）

## 非功能需求
- 标签树加载应在 300ms 内完成
- 标签操作（创建/重命名/删除）即时反映到 UI

## Skills 评估
- 树形数据结构展示：中等
- 递归路径解析与创建：中等
- 级联删除逻辑：中等
- 总体复杂度：中等
