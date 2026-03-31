# 13 - Markdown 导出

## 功能名称
数据导出为 Markdown 文件

## 用户故事
作为用户，我想将笔记导出为 Markdown 文件备份到本地存储，支持单条、按月、按年三种粒度，附件文件一起导出。

## 验收标准

### 导出入口
- [ ] 设置/菜单中提供"导出笔记"选项
- [ ] 点击后进入导出页面

### 导出选项
- [ ] 三种导出粒度可选：
  - 每条笔记单独一个 `.md` 文件
  - 同一个月的笔记合并为一个 `.md` 文件（按日期升序）
  - 同一年的笔记合并为一个 `.md` 文件（按日期升序）
- [ ] 提供"选择保存路径"按钮，使用系统文件选择器（SAF）
- [ ] 默认建议路径 `Documents/Memento_export/`
- [ ] 提供"开始导出"按钮
- [ ] 导出过程显示进度条

### 文件命名
- [ ] 单条导出：`YYYY-MM-DD_HHMM_标题.md`（标题 = 文字前 20 字符，无文字则"无标题"）
- [ ] 按月合并：`YYYY-MM.md`
- [ ] 按年合并：`YYYY.md`

### Markdown 文件内容
- [ ] 每条笔记的格式：
  ```markdown
  # 时间：2026年03月30日 星期一 21:59
  ## 文字内容
  [笔记正文]
  ## 附件
  - [图片1：文件名](attachments/文件名)
  - [视频1：文件名](attachments/文件名)
  ## 标签
  - 标签1/子标签
  - 标签2
  ```
- [ ] 合并文件中多条笔记之间用 `---` 分隔
- [ ] 无文字时"文字内容"章节显示"（无文字内容）"
- [ ] 无附件时省略"附件"章节
- [ ] 无标签时省略"标签"章节

### 附件处理
- [ ] 所有附件文件复制到与 `.md` 文件同级的 `attachments/` 文件夹
- [ ] Markdown 中使用相对路径引用附件
- [ ] 附件文件名保持原始名称（如有重名则追加序号）

### 导出完成
- [ ] 导出完成后显示成功提示，包含导出文件数和总大小
- [ ] 导出失败时显示错误信息

## 数据流
```
用户选择导出粒度 + 保存路径
  ↓ 点击"开始导出"
ExportViewModel.startExport(context)
  ↓
NoteRepository.getAllNotes()（按 createdAt 升序）
  ↓ 对每条笔记
加载附件列表 + 标签列表
  ↓
根据粒度分组笔记
  ↓ 对每个分组
MarkdownGenerator.generateNoteMarkdown() 生成内容
  ↓
通过 SAF DocumentFile API 创建 .md 文件并写入
  ↓ 对每个附件
复制附件文件到 attachments/ 目录
  ↓
更新进度 → UI 显示进度条
  ↓
导出完成，更新 ExportResult
```

## 接口契约

### ExportViewModel
```kotlin
class ExportViewModel(
    private val noteRepository: NoteRepository,
    private val tagRepository: TagRepository
) : ViewModel() {

    enum class ExportGranularity {
        PER_NOTE,    // 每条笔记一个文件
        PER_MONTH,   // 按月合并
        PER_YEAR     // 按年合并
    }

    data class UiState(
        val granularity: ExportGranularity = ExportGranularity.PER_NOTE,
        val outputUri: Uri? = null,
        val isExporting: Boolean = false,
        val progress: Float = 0f,         // 0.0 ~ 1.0
        val progressText: String = "",    // "导出中 (15/120)"
        val result: ExportResult? = null
    )

    data class ExportResult(
        val success: Boolean,
        val fileCount: Int = 0,
        val totalSize: Long = 0,       // bytes
        val errorMessage: String? = null
    )

    val uiState: StateFlow<UiState>

    fun setGranularity(granularity: ExportGranularity)
    fun setOutputUri(uri: Uri)
    fun startExport(context: Context)
}
```

### Markdown 生成器
```kotlin
object MarkdownGenerator {
    fun generateNoteMarkdown(
        note: Note,
        attachments: List<Attachment>,
        tags: List<TagInfo>
    ): String

    fun generateFileName(note: Note): String  // "YYYY-MM-DD_HHMM_标题.md"
}
```

### ExportScreen Composable
```kotlin
@Composable
fun ExportScreen(
    viewModel: ExportViewModel,
    onBack: () -> Unit
)
```

## 依赖项
- `02-data-model`（全量笔记查询、附件和标签加载）
- `03-navigation`（ExportScreen 路由）
- Android SAF（Storage Access Framework）

## 非功能需求
- 导出操作在后台协程执行，不阻塞 UI
- 大量笔记（1000+）导出时进度实时更新
- 使用 Timber 记录导出过程日志（开始、完成、错误）
- 导出过程中禁止重复触发

## Skills 评估
- Markdown 字符串拼接：低
- SAF 文件写入与目录创建：中等
- 文件复制（附件）：低
- 进度追踪与 UI 更新：中等
- 总体复杂度：中等
