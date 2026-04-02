# 01 - 项目基础与数据模型

## 项目配置
- 包名: `com.memento.app`
- minSdk: 26, targetSdk: 35, compileSdk: 34
- 语言: Kotlin 1.9.22, Compose BOM 2024.02.00
- 构建: Gradle 8.5 + KSP 1.9.22-1.0.17
- 日志: Timber (DebugTree + DebugLogTree 文件日志)

## 数据库 (Room v2.6.1)
- 数据库名: `memento_database`, version=1, exportSchema=false
- 单例模式，支持 `closeDatabase()` (WAL checkpoint + 关闭 + 清除单例)

### 实体

**Note** — 笔记
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long (PK, 自增) | |
| content | String | 笔记内容 |
| createdAt | Long | 创建时间 (epoch ms)，有索引 |
| updatedAt | Long | 更新时间 |

**Tag** — 标签 (树形结构)
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long (PK, 自增) | |
| name | String | 当前层级名称 |
| parentId | Long? | 父标签ID，null=根标签，FK CASCADE |
| level | Int | 层级深度 (0/1/2) |
| fullPath | String | 完整路径如 `工作/项目A/需求` |

**Attachment** — 附件
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long (PK, 自增) | |
| noteId | Long (FK) | 关联笔记，CASCADE 删除 |
| filePath | String | 文件路径 |
| mediaType | MediaType | IMAGE / GIF / VIDEO |
| sortOrder | Int | 排列顺序 |
| createdAt | Long | |

**NoteTagCrossRef** — 笔记-标签多对多
| 字段 | 类型 | 说明 |
|------|------|------|
| noteId | Long (PK) | FK to Note, CASCADE |
| tagId | Long (PK) | FK to Tag, CASCADE |

**NoteWithDetails** — 聚合 DTO (@Relation)
- Note + List\<Attachment\> + List\<Tag\>

**SearchHistory** — 搜索历史
- query (PK), lastUsedAt

## 架构
```
Composable → ViewModel → Repository → DAO → Room → SQLite
```
所有列表查询返回 Flow，ViewModel 通过 StateFlow 驱动 UI 重组。
