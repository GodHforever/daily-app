# 12 - 搜索功能

## 功能名称
全文搜索与搜索历史管理

## 用户故事
作为用户，我想通过关键词搜索笔记内容，快速找到目标笔记；同时系统记录我的搜索历史，方便复用。

## 验收标准

### 搜索界面
- [ ] 点击右上角搜索图标进入搜索页面
- [ ] 顶部搜索栏自动聚焦，弹出键盘
- [ ] 搜索栏下方显示搜索历史列表（未输入时）
- [ ] 输入关键词后按确认/回车执行搜索

### 搜索结果
- [ ] 搜索笔记的文字内容（LIKE 模糊匹配）
- [ ] 结果以卡片列表展示（FULL 时间模式）
- [ ] 按创建时间倒序排列
- [ ] 无匹配结果时显示"未找到相关笔记"

### 搜索历史
- [ ] 每次搜索自动记录关键词
- [ ] 去重：同一关键词仅保留最近一次记录（UPSERT）
- [ ] 按最近使用时间倒序排列
- [ ] 长按某条历史记录弹出删除选项
- [ ] 提供"清空全部历史"按钮
- [ ] 点击历史记录项自动填充到搜索栏并执行搜索

## 数据流

### 执行搜索
```
用户输入关键词 → 按回车
  ↓
SearchViewModel.search(query)
  ↓
SearchHistoryDao.upsert(SearchHistory(query, now))  // 保存历史
  ↓
NoteRepository.searchNotes(query)  // LIKE '%query%'
  ↓
为每条结果加载附件和标签 → NoteCardData
  ↓
SearchUiState.results 更新
  ↓
UI 渲染搜索结果卡片列表
```

### 搜索历史管理
```
SearchViewModel 初始化
  ↓
SearchHistoryDao.getAll() → 搜索历史 Flow
  ↓
SearchUiState.history 更新
  ↓
用户长按 → deleteHistoryItem(query)
用户点击"清空" → clearAllHistory()
```

## 接口契约

### 搜索历史实体（Room）
```kotlin
@Entity(tableName = "search_history")
data class SearchHistory(
    @PrimaryKey val query: String,
    val searchedAt: Long  // epoch millis
)
```

### SearchHistoryDao
```kotlin
@Dao
interface SearchHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(history: SearchHistory)

    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC")
    fun getAll(): Flow<List<SearchHistory>>

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM search_history")
    suspend fun deleteAll()
}
```

### SearchViewModel
```kotlin
class SearchViewModel(
    private val noteRepository: NoteRepository,
    private val searchHistoryDao: SearchHistoryDao
) : ViewModel() {

    data class UiState(
        val query: String = "",
        val results: List<NoteCardData> = emptyList(),
        val history: List<SearchHistory> = emptyList(),
        val isSearching: Boolean = false,
        val hasSearched: Boolean = false  // 区分"未搜索"和"搜索无结果"
    )

    val uiState: StateFlow<UiState>

    fun updateQuery(query: String)
    fun search(query: String)
    fun deleteHistoryItem(query: String)
    fun clearAllHistory()
}
```

### SearchScreen Composable
```kotlin
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onNoteClick: (Long) -> Unit,
    onThumbnailClick: (attachmentIndex: Int, noteId: Long) -> Unit,
    onBack: () -> Unit
)
```

## 依赖项
- `02-data-model`（NoteRepository.searchNotes、SearchHistory 实体需加入 Database）
- `05-card-display`（NoteCard 组件，FULL 模式）
- `03-navigation`（SearchScreen 路由）

## 非功能需求
- 搜索结果响应时间 < 500ms（1000+ 笔记场景）
- 搜索历史最多保留 50 条
- 键盘弹出时搜索栏不被遮挡

## Skills 评估
- Room LIKE 查询：低
- 搜索历史 UPSERT 逻辑：低
- 搜索 UI 交互（聚焦、键盘、长按菜单）：中等
- 总体复杂度：中等
