# Fix-V2-06: "那年今日"功能验证与修复

## 功能名称
"那年今日"功能完善

## 用户故事
作为用户，我想要在今日页面看到历史上同月同日的笔记，按年份分组显示，以便回顾过去的回忆。

## 验收标准
1. TodayScreen 中"那年今日"区块正常显示
2. 按年份分组，年份从大到小排列
3. 分组标题显示"年份 + 星期几"（如 `2025年 周一`）
4. 每组内每个卡片只显示时间（如 `21:59`），不显示完整日期 — 已使用 `TimeDisplayMode.TIME_ONLY`
5. 若历史上无同日笔记，显示提示文字（如"暂无历史回忆"）

## 数据流
- 输入：当前日期的 MM-dd 格式字符串
- 处理：NoteDao.getNotesOnThisDay(monthDay) 查询匹配笔记
- 输出：按年份分组的笔记列表

## 接口契约
现有接口不变。关键SQL：
```sql
SELECT * FROM notes
WHERE strftime('%m-%d', createdAt / 1000, 'unixepoch', 'localtime') = :monthDay
ORDER BY createdAt DESC
```

## 依赖项
- `TodayScreen.kt` — 展示逻辑（已实现）
- `TodayViewModel` — 数据加载（已实现）
- `NoteDao.kt` — SQL查询（已实现）
- `TimeUtils.kt` — `getMonthDay()` 方法

## 非功能需求
- 查询正确匹配跨年份同日笔记

## 当前问题分析
代码审查发现 `TodayScreen.kt` 已实现"那年今日"功能：
1. `TodayViewModel.loadData()` 正确调用 `noteRepo.getNotesOnThisDay(monthDay)` 查询
2. 已按年份分组 (`groupBy { TimeUtils.getYear(...) }`) 并从大到小排列 (`sortedByDescending`)
3. UI 中已渲染"那年今日"标题和年份分组
4. 卡片使用 `TimeDisplayMode.TIME_ONLY`

**可能的问题**：
1. `TimeUtils.getMonthDay()` 返回的格式是否正确（需要 `MM-dd` 带前导零）
2. 当没有历史笔记时，未显示"暂无历史回忆"提示文字
3. 如果数据库中没有历史数据，整个"那年今日"区块不显示（当前逻辑是 `if (groups.isNotEmpty())`）— 这可能导致用户误以为功能未实现

## 修改方案

### 1. 验证 TimeUtils.getMonthDay() 格式
- 确认返回 `MM-dd` 格式（如 `03-31` 而非 `3-31`）
- 如果格式不匹配SQL中的 `strftime('%m-%d')` 则修复

### 2. 添加"暂无历史回忆"提示
- 当 `onThisDayGroups` 为空时，在"那年今日"区块下显示提示文字
- 始终显示"那年今日"标题，空时显示提示

### 3. 确保实际数据匹配
- 排除今年的笔记（已实现：`filter { year != currentYear }`）

## Skills评估
无需外部skills。
