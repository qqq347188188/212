# AI 助手 - 海信电视版 (Android APK)

原生 Android 应用，专为海信电视（Android/VIDAA 系统）设计，支持遥控器操作和语音输入。

## 功能

- 遥控器 D-pad 导航（方向键 + 确认键）
- Android 原生语音识别（遥控器语音键触发）
- WebView 渲染的大屏 UI（暗色主题，适合客厅）
- 6 种 AI 模型支持（GPT-4o、Claude、DeepSeek、通义千问、智谱 GLM-4）
- 对话历史本地保存
- 沉浸式全屏体验

## 编译方式

### 方式一：GitHub Actions 云端编译（推荐，无需本地环境）

1. 把 `HisenseAIAssistant/` 整个目录推送到 GitHub 仓库
2. 推送后 GitHub Actions 自动触发编译
3. 在仓库的 **Actions** 标签页查看编译进度
4. 编译完成后，在 **Releases** 页面下载 `app-release.apk`

### 方式二：本地 Android Studio 编译

1. 用 Android Studio 打开 `HisenseAIAssistant/` 目录
2. 等待 Gradle 同步完成
3. 点击 **Build → Build Bundle(s) / APK(s) → Build APK(s)**
4. APK 输出在 `app/build/outputs/apk/release/app-release.apk`

### 方式三：命令行编译

```bash
cd HisenseAIAssistant
gradle assembleRelease
# 或使用 gradlew
./gradlew assembleRelease
```

## 安装到电视

1. 下载 APK 传到 U 盘
2. U 盘插入海信电视 USB 口
3. 电视上打开「文件管理」→「U盘」→ 找到 APK → 安装
4. 或用「当贝市场」等第三方安装器推送

## 使用

1. 打开 AI 助手应用
2. 首次使用点右上角 ⚙️ 设置
3. 填入 AI 服务地址和 API Key
4. 用遥控器方向键选择快捷卡片，或按语音键说话

## 项目结构

```
HisenseAIAssistant/
├── app/
│   ├── build.gradle              # 应用配置
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml   # 清单文件
│       ├── assets/
│       │   └── index.html        # 电视端 UI 页面
│       ├── java/com/hisense/aiassistant/
│       │   └── MainActivity.kt   # 主 Activity（WebView + 遥控器 + 语音）
│       └── res/
│           ├── values/
│           │   ├── strings.xml
│           │   └── themes.xml
│           └── xml/
│               └── network_security_config.xml
├── build.gradle                 # 项目级配置
├── settings.gradle
├── gradle.properties
└── .github/workflows/
    └── build-apk.yml             # GitHub Actions 云端编译
```

## 技术栈

- Kotlin + Android SDK 34
- WebView（加载本地 HTML）
- Android SpeechRecognizer（语音识别）
- Material Design 3 暗色主题
- Leanback Launcher（电视启动器入口）
