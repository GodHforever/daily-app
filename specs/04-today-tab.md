# 04 - 今天页面

## TodayScreen
- 显示当日所有笔记（按 createdAt 排序）
- 笔记卡片使用 TIME_ONLY 模式
- "那年今日" 区域: 显示历史上同月同日的笔记（按年分组，排除当日）
  - SQL: `strftime('%m-%d', createdAt/1000, 'unixepoch', 'localtime') = :monthDay`
  - 空状态显示提示文字
- TopAppBar 操作: 搜索按钮、更多菜单（导出）
- FAB: 新建笔记
