# 03 - 底部导航栏

## 功能名称
底部导航栏与 Compose Navigation 集成

## 用户故事
作为用户，我希望通过底部导航栏在五个核心功能区（今日、视图、随机、标签、全部）之间快速切换，默认进入"今日"页面。

## 验收标准
- [ ] 底部导航栏显示 5 个 Tab：今日、视图、随机、标签、全部
- [ ] 每个 Tab 有对应图标和中文标签文字
- [ ] 默认选中"今日"Tab
- [ ] 点击 Tab 切换到对应页面，当前选中 Tab 高亮
- [ ] 切换 Tab 时保留各 Tab 的滚动位置和状态（不重新创建）
- [ ] 右上角有搜索图标按钮，点击进入搜索页面
- [ ] 右上角或侧边栏有设置/菜单入口（用于导出等功能）
- [ ] 全局悬浮"添加笔记"按钮（FAB），在所有 Tab 中可见
- [ ] Navigation 路由定义清晰，包含所有需要的目标页面

## 数据流
```
用户点击 Tab
  ↓
BottomNavigation 组件
  ↓ 更新 NavController.currentDestination
NavHost
  ↓ 根据路由渲染对应 Tab 的 Composable
对应 Tab Screen
```

## 接口契约

### 路由定义
```kotlin
sealed class Screen(val route: String) {
    object Today : Screen("today")
    object CalendarView : Screen("calendar_view")
    object Random : Screen("random")
    object Tags : Screen("tags")
    object AllMedia : Screen("all_media")
    object NoteDetail : Screen("note_detail/{noteId}")
    object NoteEdit : Screen("note_edit/{noteId}")    // noteId=0 表示新建
    object Search : Screen("search")
    object TagNotes : Screen("tag_notes/{tagId}")
    object DayNotes : Screen("day_notes/{dateMillis}")
    object Export : Screen("export")
    object MediaPreview : Screen("media_preview/{noteId}/{initialIndex}")
}
```

### BottomNavItem
```kotlin
data class BottomNavItem(
    val screen: Screen,
    val label: String,       // 中文标签
    val icon: ImageVector     // Material Icon
)
```

### 主 Composable 结构
```kotlin
@Composable
fun MementoApp() {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = { MementoBottomBar(navController) },
        floatingActionButton = { AddNoteFab(onClick = { /* 导航到 NoteEdit(0) */ }) }
    ) {
        NavHost(navController, startDestination = Screen.Today.route) {
            composable(Screen.Today.route) { TodayScreen(...) }
            composable(Screen.CalendarView.route) { CalendarViewScreen(...) }
            composable(Screen.Random.route) { RandomScreen(...) }
            composable(Screen.Tags.route) { TagsScreen(...) }
            composable(Screen.AllMedia.route) { AllMediaScreen(...) }
            composable(Screen.NoteDetail.route) { NoteDetailScreen(...) }
            composable(Screen.NoteEdit.route) { NoteEditScreen(...) }
            composable(Screen.Search.route) { SearchScreen(...) }
            composable(Screen.TagNotes.route) { TagNotesScreen(...) }
            composable(Screen.DayNotes.route) { DayNotesScreen(...) }
            composable(Screen.Export.route) { ExportScreen(...) }
            composable(Screen.MediaPreview.route) { MediaPreviewScreen(...) }
        }
    }
}
```

## 依赖项
- `01-project-skeleton`（Compose + Navigation 依赖已配置）

## 非功能需求
- Tab 切换响应时间 < 100ms
- 动画过渡自然（使用 Compose Navigation 默认动画即可）

## Skills 评估
- Compose Navigation 配置：中等
- Bottom Navigation 组件：低
- 状态保持（SaveableStateHolder）：中等
- 总体复杂度：中等
