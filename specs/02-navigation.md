# 02 - 导航与页面结构

## 底部导航 (5 Tab)
| Tab | 路由 | 图标 | 页面 |
|-----|------|------|------|
| 今天 | `today` | Today | TodayScreen |
| 日历 | `calendar` | CalendarMonth | CalendarScreen |
| 随机 | `random` | Casino | RandomScreen |
| 标签 | `tags` | Style | TagsScreen |
| 全部 | `all` | List | AllScreen |

## 非 Tab 页面
| 页面 | 路由 | 参数 |
|------|------|------|
| 笔记详情 | `detail/{noteId}` | noteId: Long |
| 编辑笔记 | `edit?noteId={noteId}` | noteId: Long? (null=新建) |
| 搜索 | `search` | 无 |
| 媒体预览 | `media_preview/{noteId}/{initialIndex}` | noteId + 起始索引 |
| 导出/备份 | `export` | 无 |
| 日笔记 | `day_notes/{dateMillis}` | 日期时间戳 |
| 标签笔记 | `tag_notes/{tagId}/{tagName}` | 标签ID + URL编码名称 |

## 实现
- NavHost + Compose Navigation 2.7.7
- BottomNavBar 仅在 Tab 页面显示
- 标签名通过 URLEncoder/URLDecoder 传递（支持中文和特殊字符）
