# 07 - 标签系统

## 数据结构
- 树形层级 (最多3级)，通过 `parentId` FK 实现
- `level` (0/1/2) 和 `fullPath` (如 `工作/项目A/需求`) 冗余存储
- 删除父标签时 FK CASCADE 自动删除子标签

## 标签管理 (TagsScreen)

### 标签列表
- LazyColumn 展示所有标签，按 fullPath 字母排序
- 缩进: `level * 24.dp`
- 每个标签显示: fullPath + (笔记数) + 箭头
- **笔记计数包含子标签**: `getAllDescendantTagIds(tagId)` 递归获取后代ID → `getNoteCountByTags(allIds)` 批量统计

### 新建标签
- FAB 打开对话框，输入路径 (用 `/` 分隔层级)
- `createTag("甲/乙/丙")`: 逐级查找/创建，复用已存在的中间层级

### 重命名标签
- 长按 → 菜单 → 重命名
- 对话框初始值: `tag.fullPath`
- **支持跨层级重命名**: 输入始终作为完整目标路径解析
  - `工作/项目A` → `项目A` (移至根级)
  - `工作/项目A` → `生活/项目A` (移至另一分支)
  - 自动创建不存在的中间层级
- **标签合并**: 目标路径已存在时弹出合并确认对话框
  - 合并操作: 转移笔记关联 + 迁移子标签 + 删除源标签
- 递归更新子标签的 fullPath 和 level

### 删除标签
- 长按 → 菜单 → 删除
- 确认对话框: "确定删除标签及其所有子标签吗？"
- FK CASCADE 自动删除子标签和 NoteTagCrossRef

## 标签笔记列表 (TagNotesScreen)

### 层级包含关系
- 点击标签 → 显示该标签**及所有后代标签**的笔记
- 实现: `listOf(tagId) + getAllDescendantTagIds(tagId)` → `getNoteIdsByTags(allIds)` → `getNotesByIds(noteIds)`
- 笔记自动去重，按 createdAt 倒序排列

### 页面展示
- TopAppBar 显示标签名
- NoteCard (FULL 模式) + "跳转到当日" 按钮 (OpenInNew 图标)
- 点击跳转按钮 → DayNotesScreen

## DAO 扩展方法
- `getChildTagIds(parentId)`: 直接子标签 ID 列表
- `getNoteIdsByTags(tagIds)`: IN 子句批量查询，DISTINCT 去重
- `getNoteCountByTags(tagIds)`: IN 子句批量计数，DISTINCT 去重
- `getAllDescendantTagIds(tagId)`: Repository 层递归实现
