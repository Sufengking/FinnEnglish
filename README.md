# Finn学英语（FinnEnglish）

一款专为 **「半年无障碍日常交流 + 一年达到英语六级词汇量」** 设计的 Android 离线优先英语学习 APP。支持 **纯离线学习** 或 **离线/在线并存**：在线时可直连任意 OpenAI 兼容大模型进行词汇语境检验、互动口语陪练、学习诊断，并一键生成/同步离线复习包，断网照样流畅学习。

## 核心亮点

### 1. 完整离线核心内容（开箱即用，零网络也能学完）
- **7,150 个精选分级词条**（APK 内自动压缩约 1.1 MB，内置于 `assets/data/vocab_core.json`）：
  - **日常核心 (`daily`)**：1,984 词（半年交流高频底座）
  - **四级核心 (`cet4`)**：3,105 词（生活、阅读与职场必备）
  - **六级进阶 (`cet6`)**：2,061 词（一年六级词汇量达标）
  - 99.7% 附美式/英式音标，98.3% 附中英双语例句与高频搭配短语。
- **24 个高频日常交流情景对话**（覆盖生存破冰、生活旅行、职场与深度表达 3 个阶段），含核心句型、逐句 TTS 朗读、中文遮罩自测、分支应答互动小测。
- **120 句生存口语金句**（6 大主题 × 20 句，含地道语境贴士与收藏）。
- **180 天 / 365 天五阶段成长路线图**，实时追踪双目标进度环、连续打卡天数与预计达成天数。
- **离线 SM-2 间隔重复背词 + 离线 4 模式测验**（英译中 / 中译英 / 例句填空 / 听音辨词）+ **高频错词本** + **离线智能诊断引擎** + **离线对话模拟器**。
- **离线发音（Android 系统 TTS）**：支持美音/英音切换、语速调节与一键跳转系统下载离线英语语音包。

### 2. 在线 AI 增强与「同步离线内容」
在「设置 -> 在线 AI 服务」中填入任意 **OpenAI 兼容 API**（内置 DeepSeek、通义千问、硅基流动、OpenAI、本地 Ollama 一键预设），API Key 使用 **Android Keystore AES-GCM** 加密保存在本机：
- **AI 语境检验**：根据你的当前词库和薄弱错词动态命制语境单选题并附中文解析。
- **AI 互动口语陪练**：支持语音输入（动态申请麦克风权限）、自然回复、实时纠错与更地道表达建议；推荐的新词可**一键保存到离线 AI 生词本**，断网继续背。
- **AI 学习诊断 & 生成离线定制包**：结合打卡节奏、遗忘率、测验正确率与错词分析下一步该怎么学，并**自动生成包含重点词 + 例句 + 微对话的离线复习包存入本地 Room 数据库**。
- **远端扩展词包同步**：支持填入 HTTPS `pack_manifest.json` 清单地址（示例模板见 [pack_manifest.example.json](content-packs/pack_manifest.example.json)）增量下载词包与场景包到本地缓存。
- **本地 JSON 备份与恢复**：随时导出全部掌握进度、SRS 状态、打卡日志与自定义词包，或导入恢复/导入第三方扩展词包。
- **纯离线总开关**：顶栏与设置页一键切换「纯离线模式」，强制禁用一切网络请求。

## 构建 APK 的方式

> 本工程位于 `f:\AI_WorkSpace\AntigravityWorkSpace\SDK\FinnEnglish`（与「Finn阅」源码完全隔离）。因为当前开发机未安装 JDK / Android SDK，推荐以下方式构建可安装的 `.apk`：

### 方式一：GitHub Actions 云端自动打包（推荐，免本地配环境）
1. 在 `FinnEnglish` 目录单独初始化 Git 仓库并推送到你的 GitHub 新仓库（例如 `FinnEnglish`）：
   ```powershell
   cd F:\AI_WorkSpace\AntigravityWorkSpace\SDK\FinnEnglish
   git init
   git add .
   git commit -m "feat: initial FinnEnglish Android app"
   git branch -M main
   git remote add origin https://github.com/<你的用户名>/FinnEnglish.git
   git push -u origin main
   ```
2. 打开仓库 **Actions** 页面，等待 `Build FinnEnglish Debug APK` 自动完成（执行 `gradle testDebugUnitTest` 与 `gradle assembleDebug`）。
3. 在构建详情底部 **Artifacts** 下载 `FinnEnglish-debug-apk`，拷贝至安卓手机安装即可。

### 方式二：Android Studio 本地编译
1. 安装 Android Studio（自带 JDK 17 与 Android SDK 35）。
2. 直接打开 `F:\AI_WorkSpace\AntigravityWorkSpace\SDK\FinnEnglish` 目录。
3. 等待 Gradle 同步完成后，点击 **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**，输出位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 工程技术栈
- Kotlin 2.0.21 + Jetpack Compose + Material 3（BOM 2024.12.01）
- Navigation Compose 2.8.5 + Room 2.6.1（KSP）+ DataStore Preferences 1.1.1
- OkHttp 4.12.0 + `kotlinx-serialization-json` 1.7.3 + Android Keystore AES-GCM
- 兼容 Android 7.0+ (`minSdk = 24`)，目标 Android 15 (`targetSdk = 35`)

## 开源致谢
- 内置离线词库整理自 [KyleBing/english-vocabulary](https://github.com/KyleBing/english-vocabulary)（BSD 3-Clause License）。
