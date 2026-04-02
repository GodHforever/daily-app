# 09 - 搜索

## SearchScreen
- TopAppBar 内嵌搜索框，自动聚焦
- 搜索方式: SQL LIKE (`content LIKE '%keyword%'`)
- 结果: NoteCard (FULL 模式) LazyColumn

### 搜索历史
- 实体: `SearchHistory(query PK, lastUsedAt)`
- UPSERT: 搜索时插入/更新 lastUsedAt
- 显示: 按 lastUsedAt 倒序排列
- 交互: 点击历史项填入搜索框并搜索，长按删除单条，全部清除按钮
