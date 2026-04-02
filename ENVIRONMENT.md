# Memento 开发环境配置

## 系统要求

| 项目 | 要求 |
|------|------|
| 操作系统 | Linux / macOS / Windows |
| Java | JDK 17+ |
| Android SDK | API 34 (compileSdk) |
| Android Build Tools | 34.0.0+ |
| Gradle | 8.5+（项目使用系统 Gradle，非 Gradle Wrapper） |

## Android SDK 组件

通过 `sdkmanager` 安装以下组件：

```bash
sdkmanager "platforms;android-34"
sdkmanager "platforms;android-35"
sdkmanager "build-tools;34.0.0"
```

## 环境变量

```bash
export ANDROID_HOME=/path/to/android-sdk
export PATH=$PATH:$ANDROID_HOME/tools:$ANDROID_HOME/platform-tools
```

## 构建方式

本项目使用系统安装的 Gradle（非 `./gradlew`），在 Docker 容器 `gh_exp` 中构建：

```bash
# 调试构建
docker exec -w /p/daily-app gh_exp bash -c \
  "export ANDROID_HOME=/opt/android-sdk && gradle assembleDebug --no-daemon"

# 运行单元测试
docker exec -w /p/daily-app gh_exp bash -c \
  "export ANDROID_HOME=/opt/android-sdk && gradle testDebugUnitTest --no-daemon"

# 清理并重新构建
docker exec -w /p/daily-app gh_exp bash -c \
  "export ANDROID_HOME=/opt/android-sdk && gradle clean assembleDebug --no-daemon"
```

### Docker 容器配置

| 项目 | 值 |
|------|---|
| 基础镜像 | ubuntu:22.04 |
| Java | OpenJDK 17 |
| Gradle | 8.5（系统安装） |

## APK 输出位置

```
app/build/outputs/apk/debug/app-debug.apk
```

## Android 版本兼容性

| 项目 | API 级别 | Android 版本 | 说明 |
|------|---------|-------------|------|
| minSdk | 26 | Android 8.0 (Oreo) | 最低支持版本 |
| targetSdk | 35 | Android 15 | 目标优化版本 |
| compileSdk | 34 | Android 14 | 编译使用的 SDK |

### 版本兼容说明

- **Android 8.0 (API 26)**: 最低支持。使用 `FileProvider` 替代直接文件 URI，使用 SAF (Storage Access Framework) 访问外部存储
- **Android 10 (API 29)**: Scoped Storage 限制。应用使用 SAF 和 `MediaStore` API，不受影响
- **Android 13 (API 33)**: 细粒度媒体权限。使用 `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` 替代旧的 `READ_EXTERNAL_STORAGE`
- **Android 14-15 (API 34-35)**: 完全兼容

## 依赖清单

### 核心框架
| 依赖 | 版本 | 用途 |
|------|------|------|
| Kotlin | 1.9.22 | 编程语言 |
| KSP | 1.9.22-1.0.17 | Room 编译时注解处理 |
| Compose BOM | 2024.02.00 | UI 框架版本管理 |
| Compose Compiler | 1.5.8 | Compose 编译器扩展 |

### Android Jetpack
| 依赖 | 版本 | 用途 |
|------|------|------|
| activity-compose | 1.8.2 | Activity 与 Compose 集成 |
| navigation-compose | 2.7.7 | 页面导航 |
| lifecycle-runtime-compose | 2.7.0 | 生命周期感知 |
| lifecycle-viewmodel-compose | 2.7.0 | ViewModel 集成 |
| room-runtime / room-ktx | 2.6.1 | 本地数据库 |
| core-ktx | 1.12.0 | Kotlin 扩展 |
| documentfile | 1.0.1 | SAF 文件操作 |
| appcompat | 1.6.1 | 向后兼容 |

### 第三方库
| 依赖 | 版本 | 用途 |
|------|------|------|
| Coil (compose/gif/video) | 2.5.0 | 图片/GIF/视频缩略图加载 |
| Media3 ExoPlayer | 1.2.1 | 视频播放 |
| Timber | 5.0.1 | 日志框架 |

### 测试
| 依赖 | 版本 | 用途 |
|------|------|------|
| JUnit | 4.13.2 | 单元测试 |
| kotlinx-coroutines-test | 1.7.3 | 协程测试 |
| Espresso | 3.5.1 | UI 测试 |
| Compose UI Test | BOM | Compose 组件测试 |
