# 03 - 笔记增删改查与展示

## 笔记编辑 (EditScreen)
- 新建: noteId=null，默认当前时间
- 编辑: 加载已有笔记内容、附件、标签
- 内容: TextField 多行输入
- 日期时间: DatePicker + TimePicker
- 附件: 从相册选择图片/视频，支持拍照；检测 MIME 类型区分 IMAGE/GIF/VIDEO
- 标签: 勾选已有标签或内联创建新标签（斜线语法 `a/b/c`）
- 保存: 插入/更新 Note → 保存 Attachments → 更新 NoteTagCrossRef

## 笔记卡片 (NoteCard 组件)
- 时间显示: FULL 模式 (`2026/3/30 周一 21:59`) 或 TIME_ONLY 模式 (`21:59`)
- 内容预览: 最多3行，超出省略
- 缩略图网格: 1张=1列，2张=2列，3+张=3列，最多显示9张，超出显示 `+N`
- 标签气泡: FlowRow 排列
- 点击: 卡片→详情页，缩略图→媒体预览

## 笔记详情 (DetailScreen)
- 完整展示: 格式化日期、全文内容、所有附件、标签列表
- 操作: 编辑按钮→EditScreen，删除按钮→确认对话框
- 附件: 点击进入全屏媒体预览

## 媒体预览 (MediaPreviewScreen)
- HorizontalPager 左右滑动切换附件
- 图片: 双指缩放 (transformable)，仅 scale=1f 时允许翻页
- 视频: ExoPlayer 内联播放，翻页时自动暂停
- GIF: Coil ImageDecoderDecoder 动画播放
- 视频缩略图: Coil VideoFrameDecoder 提取首帧
