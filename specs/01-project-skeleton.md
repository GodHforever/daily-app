# 01 - 项目骨架初始化

## 功能名称
项目初始化与基础框架搭建

## 用户故事
作为开发者，我需要一个结构清晰的 Android 项目骨架，以便后续所有功能模块可以在统一的包结构和依赖管理下开发。

## 验收标准
- [ ] 项目使用 `com.memento.app` 包名，minSdk=26，targetSdk=34
- [ ] Gradle 配置完成，所有依赖（Room+KSP、Compose+Material3、Coil、Media3 ExoPlayer、Timber）可正常解析且编译通过
- [ ] Application 类 `MementoApp` 存在且在 `AndroidManifest.xml` 中注册
- [ ] Timber 在 `MementoApp.onCreate()` 中初始化，Debug 构建植入 `DebugTree`
- [ ] Release 构建类型启用 `minifyEnabled`、`shrinkResources`，配置 ProGuard 规则
- [ ] 运行 `gradle assembleDebug` 可成功生成 APK
- [ ] 包结构包含以下顶层分包：`data`、`ui`、`util`

## 数据流
无数据流（纯工程配置）。

## 接口契约

### MementoApp
```kotlin
class MementoApp : Application() {
    override fun onCreate()  // 初始化 Timber
}
```

## 依赖项
无外部功能依赖，这是所有其他模块的基础。

## 非功能需求
- APK 可直接安装到设备
- 编译产物可通过单条命令获得（`gradle assembleDebug`）
- 日志系统就绪，后续模块可直接使用 `Timber.d/i/w/e`

## Skills 评估
- Gradle 构建配置：中等
- Android Application 生命周期：低
- 总体复杂度：低
