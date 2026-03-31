# Fix-V2-04: 标签功能修复

## 功能名称
标签功能稳定性修复与交互完善

## 用户故事
作为用户，我想要标签页面稳定不闪退，能正常浏览、重命名标签，点击标签查看关联笔记，以便通过标签组织和检索笔记。

## 验收标准
1. 标签页面不闪退，标签列表正常显示
2. 点击标签跳转到"标签笔记列表页"，显示所有带该标签的笔记
3. 标签笔记列表中每个卡片右上角有"跳转"按钮
4. 点击跳转按钮，进入该笔记所在日期的所有笔记列表（DayNotesScreen）
5. 长按标签显示菜单（重命名、删除）
6. 重命名对话框正常工作，修改后标签名立即更新
7. 删除标签有确认对话框，删除后子标签和关联关系也清理

## 数据流
- TagsScreen → 点击Tag → TagNotesScreen(tagId) → 显示关联笔记
- TagNotesScreen → 点击跳转按钮 → DayNotesScreen(dateMillis)
- TagsScreen → 长按Tag → 重命名/删除

## 接口契约
现有接口已正确定义，无需修改签名。关键路由：
- `Screen.TagNotes.createRoute(tagId, tagName)` — 已定义
- `Screen.DayNotes.createRoute(dateMillis)` — 已定义

## 依赖项
- `TagsScreen.kt` — 标签列表页
- `TagNotesScreen.kt` — 标签笔记列表页
- `TagsViewModel` — 标签数据管理
- `TagDao.kt` — 标签数据查询
- `TagRepositoryImpl.kt` — 标签仓库
- `NavGraph.kt` — 导航路由

## 非功能需求
- 标签页面稳定，无闪退
- 删除操作有确认，防误操作

## 当前问题分析
1. **闪退根源**：`TagsViewModel.loadTags()` 中对每个 tag 调用 `tagRepo.getNoteCountByTag(tag.id)`，这是 suspend 函数但在 `Flow.collect` lambda 内逐个调用，可能因tag被删除（级联删除不完整）导致异常。另外 `TagNotesScreen` 中调用了 `tagRepo.getTagsForNote(tagId)` 但这个方法参数是 noteId 不是 tagId，逻辑错误（虽然结果被忽略）。
2. **TagNotesScreen查询方式低效**：当前通过 `getAllNotesWithDetails()` 获取全部笔记再在内存过滤，应该在DAO层添加按tag查询的方法。
3. **重命名逻辑不完整**：`renameTag()` 只更新当前标签的 name 和 fullPath，不更新子标签的 fullPath。
4. **删除不级联子标签**：Room的外键级联需要配置，当前 Tag 实体的 ForeignKey 需确认是否设置了 `onDelete = CASCADE`。

## 修改方案

### 1. 修复闪退 — TagsViewModel
- 在 `loadTags()` 中添加 try-catch 保护 `getNoteCountByTag` 调用
- 移除 `TagNotesScreen` 中无意义的 `tagRepo.getTagsForNote(tagId)` 调用

### 2. 添加DAO层按标签查笔记方法 — TagDao
```kotlin
@Query("""
    SELECT DISTINCT noteId FROM note_tag_cross_ref WHERE tagId = :tagId
""")
suspend fun getNoteIdsByTag(tagId: Long): List<Long>
```

### 3. 优化 TagNotesScreen 查询
- 使用新的 DAO 方法获取 noteId 列表，再批量查询笔记详情
- 或在 NoteDao 中添加按 noteId 列表查询的方法

### 4. 修复重命名 — 更新子标签的 fullPath
- `renameTag()` 中除了更新当前标签，还要递归更新所有子标签的 fullPath

### 5. 确认删除级联
- 检查 Tag 实体的 ForeignKey 设置
- 必要时手动删除子标签和关联记录

## Skills评估
无需外部skills。
