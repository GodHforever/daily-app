# Fix-V2-02: 视频功能修复

## 功能名称
视频播放功能实现

## 用户故事
作为用户，我想要在笔记中添加视频后能正常预览和播放视频，以便保存和回顾视频回忆。

## 验收标准
1. 卡片缩略图正确显示视频第一帧，并叠加播放图标（▶）— 已实现
2. 全屏预览页中，视频类型附件使用ExoPlayer播放，而非仅显示静态图
3. 视频播放器提供播放/暂停控制
4. 视频支持保存到相册（MediaStore.Video）
5. 切换pager页面时，离开的视频自动暂停
6. 退出预览页时，视频释放资源

## 数据流
- 输入：Attachment(mediaType=VIDEO, filePath)
- 处理：ExoPlayer加载本地视频文件播放
- 输出：视频播放画面 + 控制UI

## 接口契约
`MediaPreviewScreen` 接口不变。内部根据 `attachment.mediaType` 判断渲染图片还是视频。

## 依赖项
- Media3 ExoPlayer — 已在 build.gradle.kts 中配置
- `MediaPreviewScreen.kt` — 需增加视频播放逻辑
- Coil video 模块 — 已配置，用于缩略图

## 非功能需求
- 视频播放流畅，无内存泄漏
- 播放器生命周期正确管理

## 当前问题分析
- `MediaPreviewScreen` 对所有媒体类型都使用 `AsyncImage` 渲染，视频只显示静态帧
- ExoPlayer 依赖已添加但未使用

## 修改方案
修改 `MediaPreviewScreen.kt`：
1. 新增 `VideoPlayer` composable，使用 `AndroidView` 包装 `PlayerView`
2. 在 `HorizontalPager` 中根据 `mediaType` 分支：IMAGE/GIF → `ZoomableImage`，VIDEO → `VideoPlayer`
3. 使用 `DisposableEffect` 管理 ExoPlayer 生命周期
4. 监听 pager 页面切换，非当前页的视频暂停
5. 保存视频到相册使用 `MediaStore.Video.Media`

## Skills评估
无需外部skills。
