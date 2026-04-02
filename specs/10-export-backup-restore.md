# 10 - 导出、备份与恢复

## Markdown 导出
- 三种粒度: 每条笔记一个文件 / 按月合并 / 按年合并
- SAF 文件选择器选择目标目录
- 格式: Markdown，含时间/内容/附件链接/标签
- 附件复制到 `attachments/` 子目录

## 数据备份 (.memento 导出)
- 选项: "包含媒体附件"(Switch) / "仅数据库"
- 流程:
  1. 关闭 Room 数据库 (`closeDatabase()` — WAL checkpoint + close + 清除单例)
  2. 定位 `memento_database` + `-shm` + `-wal` 文件
  3. 使用 ZipOutputStream 写入 SAF 提供的 OutputStream
  4. 如含附件，遍历 `filesDir/attachments/` 写入 ZIP 的 `attachments/` 路径
  5. 关闭 ZIP，重新打开数据库
- 文件名: `Memento_Backup_YYYYMMDD_HHMMSS.memento`
- 完成后显示文件大小

## 数据恢复 (.memento 导入)
- SAF 文件选择器选择 `.memento` 文件
- 验证: ZipInputStream 检查是否包含 `memento_database` 条目
- 确认覆盖对话框: "导入将覆盖当前所有数据，此操作不可撤销"
- 原子替换流程:
  1. 解压到 `cacheDir/restore_temp/`
  2. 验证解压数据库可被 SQLiteDatabase 打开
  3. 关闭 Room 数据库
  4. 备份当前文件为 `.bak`
  5. 移动临时文件到正式位置
  6. 恢复附件目录 (如有)
  7. 失败时从 `.bak` 回滚
  8. 清理临时文件
- 成功后提示重启，提供"立即重启"按钮

## 调试工具
- **崩溃日志**: 未处理异常自动捕获，结构化 Markdown 格式 (设备/版本/堆栈)，最多10个文件，支持分享导出
- **调试日志**: Timber DebugLogTree 写入 `debug_logs/` 目录，每日一个文件，超过10个自动删除最旧的，支持合并导出
- **版本显示**: 导出页面底部显示 `版本: x.x.x (code)`
