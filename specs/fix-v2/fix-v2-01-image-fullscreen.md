# Fix-V2-01: 图片全屏预览功能完善

## 功能名称
图片全屏预览优化（点击关闭 + 图片铺满 + 视频播放集成）

## 用户故事
作为用户，我想要在全屏预览图片时，图片能铺满屏幕、支持左右滑动切换、点击空白区域即可关闭，以便更流畅地浏览笔记中的媒体内容。

## 验收标准
1. 全屏预览模式下，图片居中显示、保持宽高比、尽可能铺满屏幕（移除多余padding）
2. 支持左右滑动切换同一笔记内的上一张/下一张媒体（已有HorizontalPager，需确认正常工作）
3. 单击屏幕任意非按钮区域即可退出全屏预览，返回上一页
4. 双击缩放功能保留（单击退出 vs 双击缩放需通过tap延迟区分）
5. 顶部工具栏（页码、返回键、保存按钮）保持可用
6. 捏合缩放功能正常

## 数据流
- 输入：attachments列表 + initialIndex
- 处理：HorizontalPager渲染，手势检测区分单击/双击
- 输出：图片显示 / 退出预览

## 接口契约
现有组件 `MediaPreviewScreen` 签名不变：
```kotlin
fun MediaPreviewScreen(
    attachments: List<Attachment>,
    initialIndex: Int,
    onDismiss: () -> Unit
)
```

## 依赖项
- `MediaPreviewScreen.kt` — 全屏预览组件（已有）
- `NavGraph.kt` — 导航路由（已有）

## 非功能需求
- 手势响应灵敏，单击/双击判定无误
- 大图不卡顿

## 当前问题分析
1. `ZoomableImage` 中 `.padding(16.dp)` 导致图片不铺满，需移除
2. 单击退出未实现 — `detectTapGestures` 的 `onTap` 回调未设置
3. 单击退出与双击缩放冲突 — Compose 的 `detectTapGestures` 已内建延迟区分，只需同时提供 `onTap` 和 `onDoubleTap` 回调

## 修改方案
仅修改 `MediaPreviewScreen.kt`：
1. `ZoomableImage` 移除 `.padding(16.dp)`
2. 在 `detectTapGestures` 中增加 `onTap` 回调 → 当 scale == 1f 时调用 `onDismiss()`
3. 将 `onDismiss` 传入 `ZoomableImage`

## Skills评估
无需外部skills。
