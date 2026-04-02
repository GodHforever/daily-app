# Memento — 个人日记与笔记应用

Memento 是一款纯本地的 Android 日记/笔记应用，支持文字、图片、GIF、视频附件，提供多维度浏览（日历、随机、标签、全部媒体）以及完整的数据备份与恢复功能。

**当前版本**: 1.7.0 (7)

## 功能概览

### 笔记管理
- **创建/编辑笔记**: 支持文字内容、日期时间选择、多媒体附件（图片/GIF/视频）、标签关联
- **笔记详情**: 完整展示笔记内容、附件画廊、标签列表
- **笔记搜索**: 全文搜索笔记内容，支持搜索历史记录

### 五大浏览视图（底部导航）

| 标签页 | 功能 |
|--------|------|
| **今天** | 显示当日所有笔记，快速新建入口 |
| **日历** | 月视图（含日缩略图）+ 年视图（含图片缩略图），支持左右滑动切换月份、年月选择器快速跳转 |
| **随机** | 随机展示一条笔记，可跳转到该日全部笔记 |
| **标签** | 树形标签管理（最多三级），支持创建/重命名/删除/合并，点击标签显示包含所有子标签的笔记 |
| **全部** | 按日期分组的媒体缩略图画廊，三列瀑布流布局 |

### 标签系统
- **树形层级**: 支持最多三级标签（如 `工作/项目A/需求`）
- **斜线语法创建**: 输入 `甲/乙/丙` 自动创建完整层级
- **包含关系**: 点击父标签显示所有后代标签的笔记
- **跨层级重命名**: 支持 `工作/项目A` → `项目A`（移至根级）等操作
- **标签合并**: 目标标签已存在时提示合并，自动转移笔记和子标签
- **笔记计数**: 显示含子标签的总笔记数

### 媒体支持
- **图片**: 支持 JPG/PNG/WebP，方形缩略图裁剪
- **GIF**: 动画播放，带 GIF 标签标识
- **视频**: ExoPlayer 播放，带播放按钮覆盖层
- **全屏预览**: 左右滑动切换、双指缩放、视频内联播放

### 数据备份与恢复
- **导出备份**: 将数据库和附件打包为 `.memento` 文件（ZIP 格式），支持"仅数据库"或"含附件"两种模式
- **导入恢复**: 选择 `.memento` 文件，验证 → 确认覆盖 → 原子替换（失败自动回滚）→ 重启应用
- **Markdown 导出**: 按笔记/按月/按年导出为 Markdown 文件

### 调试工具
- **崩溃日志**: 自动捕获未处理异常，结构化记录，支持导出分享
- **调试日志**: Timber 日志写入文件（每日一个，自动清理超过10个），支持导出分享
- **版本显示**: 导出页面底部显示当前版本号

## 技术架构

```
UI Layer (Jetpack Compose + Material 3)
  ↓ StateFlow / collectAsState
ViewModel Layer (MVVM)
  ↓ suspend + Flow
Repository Layer
  ↓
DAO Layer (Room)
  ↓
SQLite Database (本地)
```

### 技术栈

| 组件 | 技术 | 版本 |
|------|------|------|
| 语言 | Kotlin | 1.9.22 |
| UI 框架 | Jetpack Compose + Material 3 | BOM 2024.02.00 |
| 导航 | Navigation Compose | 2.7.7 |
| 数据库 | Room (SQLite) | 2.6.1 |
| 图片加载 | Coil (含 GIF/视频缩略图) | 2.5.0 |
| 视频播放 | Media3 ExoPlayer | 1.2.1 |
| 日志 | Timber | 5.0.1 |
| 编译处理 | KSP | 1.9.22-1.0.17 |

### Android 版本要求

| 项目 | 值 |
|------|---|
| 最低支持版本 | Android 8.0 (API 26) |
| 目标版本 | Android 15 (API 35) |
| 编译版本 | API 34 |

> Android 8.0 (Oreo) 及以上设备均可运行。覆盖约 95%+ 的活跃 Android 设备。

## 项目结构

```
app/src/main/java/com/memento/app/
├── data/
│   ├── local/
│   │   ├── MementoDatabase.kt          # Room 数据库（单例，含关闭/重建）
│   │   ├── dao/                        # 数据访问对象
│   │   │   ├── NoteDao.kt
│   │   │   ├── TagDao.kt
│   │   │   ├── AttachmentDao.kt
│   │   │   └── SearchHistoryDao.kt
│   │   └── entity/                     # 实体定义
│   │       ├── Note.kt
│   │       ├── Tag.kt                  # 树形标签（parentId, level, fullPath）
│   │       ├── Attachment.kt           # 媒体附件（IMAGE/GIF/VIDEO）
│   │       ├── NoteTagCrossRef.kt      # 笔记-标签多对多关联
│   │       └── NoteWithDetails.kt      # 聚合查询 DTO
│   └── repository/                     # 仓库层
├── ui/
│   ├── navigation/                     # 路由定义 + NavHost
│   ├── today/                          # 今天
│   ├── calendar/                       # 日历（月视图+年视图+年月选择器）
│   ├── random/                         # 随机
│   ├── tags/                           # 标签管理 + 标签笔记列表
│   ├── all/                            # 全部媒体
│   ├── detail/                         # 笔记详情
│   ├── edit/                           # 笔记编辑
│   ├── search/                         # 搜索
│   ├── day/                            # 日笔记列表
│   ├── export/                         # 导出/备份/恢复
│   ├── components/                     # 共享组件（NoteCard, MediaPreview等）
│   └── theme/                          # Material 3 主题
├── util/
│   ├── TimeUtils.kt                    # 时间格式化工具
│   ├── BackupManager.kt               # 备份导出/导入
│   ├── DebugLogTree.kt                 # 文件日志 Timber Tree
│   ├── DebugLogExporter.kt            # 调试日志导出
│   └── CrashLogExporter.kt            # 崩溃日志导出
├── MainActivity.kt
└── MementoApplication.kt              # 应用初始化（Coil, Timber, 崩溃捕获）
```

## 数据存储

所有数据存储在应用私有目录，无需网络连接：

| 数据 | 位置 |
|------|------|
| 数据库 | `/data/data/com.memento.app/databases/memento_database` |
| 媒体附件 | `/data/data/com.memento.app/files/attachments/` |
| 崩溃日志 | `/data/data/com.memento.app/files/crash_logs/` |
| 调试日志 | `/data/data/com.memento.app/files/debug_logs/` |

## 权限说明

| 权限 | 用途 |
|------|------|
| `READ_MEDIA_IMAGES` | 从设备相册选择图片附件 |
| `READ_MEDIA_VIDEO` | 从设备相册选择视频附件 |
| `CAMERA` | 拍照添加图片附件 |
