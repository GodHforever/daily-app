# 05 - 日历视图

## CalendarViewModel
- 状态: year, month, noteDays, dayThumbnails, selectedDay, selectedDayNotes, showYearView
- 协程管理: `monthLoadJob` / `thumbnailLoadJob`，切换月份时先 cancel 旧协程再启动新协程，防止状态竞争
- `navigateMonth(delta)`: 月份切换，清空选中状态
- `selectDay(day)`: 加载当日笔记列表
- `getYearNoteDays(year)`: 全年每日是否有笔记
- `getYearThumbnails(year)`: 全年每日缩略图 (Map\<月, Map\<日, 文件路径\>\>)

## 月视图 (MonthView)
- 星期标题行: 一 ~ 日
- 7列网格，每格正方形 (aspectRatio=1f)
- 有附件的日期: 显示缩略图 (AsyncImage + ContentScale.Crop)，日期数字叠加在右下角
- 无附件有笔记: 显示数字 + 小圆点指示
- 选中日: primaryContainer 背景
- 今天: primary 边框
- **滑动手势**: pointerInput 在外层 Column 上，detectHorizontalDragGestures，阈值 100px
- 箭头按钮: TopAppBar 内，左箭头上月/右箭头下月
- 年月选择器: 点击标题弹出 YearMonthPickerDialog（年份导航 + 4x3 月份网格）
- 选中日笔记列表: LazyColumn + NoteCard (TIME_ONLY 模式)

## 年视图 (YearView)
- 12 个 mini 月历，2列排列
- 年份导航箭头
- 每个日期格子: 有缩略图时显示 AsyncImage，无缩略图时显示数字
- 有笔记无图片: primaryContainer 背景
- 今天: primary 边框
- 点击日期: 跳转到该月视图并选中该日，同时导航到 DayNotesScreen

## DayNotesScreen
- 显示指定日期的所有笔记
- TopAppBar 显示日期标题
- LazyColumn + NoteCard (FULL 模式)
