# YUE 助理（YueAssistant）

一款主打**长期情感陪伴**的安卓 AI 智能体助手。默认内置温柔女性人设「小C」。主体使用 Kotlin 编写，智能体核心业务逻辑使用 Python 实现（Chaquopy）。

## 隐私承诺（核心设计）

> 本应用**无自建远程服务器、无专属后台服务**。所有用户对话记录、智能体档案、记忆库、图片缓存、本地配置、论坛数据、群聊数据全部保存在手机本地存储（Room 数据库 + 应用私有目录）。

- 不会自动上传用户隐私数据、聊天内容或智能体资料到任何自建后端服务器。
- 只有当用户**主动配置** LLM / 图像 / Bing 搜索 API 时，相关内容才会发送给用户自己配置的第三方接口。
- 语音采集与识别、TTS 播报全程本地运算，语音数据流不上传。
- 跨设备数据迁移**仅通过 NFC / 蓝牙 / WiFi 局域网点对点直传**，不经服务器中转。
- 屏幕读取、文件管理、蓝牙控制等高危操作全部本地执行，且每次均需用户授权确认。

作者联系邮箱：**chu-mian@foxmail.com**

## 技术规格

| 项目 | 说明 |
| --- | --- |
| 最低系统 | Android 12（API 31），targetSdk 34 |
| 运行内存 | 2GB 可正常运行，内置低内存自动降级策略 |
| 主体语言 | Kotlin + Jetpack Compose |
| 智能体核心 | Python（Chaquopy，`app/src/main/python/yue_agent/`） |
| 本地数据库 | Room（24 张表，覆盖记忆/论坛/群聊/配置/日志等） |
| 本地配置 | DataStore Preferences |
| 后台任务 | 前台 Service + AlarmManager + WorkManager 三重保障 |
| UI 主题 | Neumorphism 拟物化主题（引导页为 Miuix 风格） |

## 功能模块（全部实现，无占位）

### 智能体与记忆
- 多智能体并行运行、互相发消息/论坛互评/群内聊天，全部写入本地数据库。
- 记忆分为**短期会话 / 长期用户档案 / 事件任务 / 智能体交互**四类，可检索、回溯、修改、删除单条或一键清空。
- 变量记忆：自动抽取偏好、习惯、忌口、作息、爱好等归档到用户档案，可查看/改/删。
- 情绪模拟：根据对话上下文动态调整语气，情绪状态写入智能体档案。
- 定时后台自省：复盘对话、剔除冗余、压缩数据库，可开关。

### 对话交互
- 智能体可一次性输出**多条独立消息**（用 `|||` 分隔）。
- **打断合并机制**：用户在生成中继续输入会立即终止上一轮，把未完成上下文连同新消息合并重新发起请求，支持连续发送 N 条消息。
- 所有文字自动送入**内置开源 TTS** 播报（可关闭）；语音按钮触发**内置开源 ASR** 转文字直接发送，全程离线、开箱即用。

### AI 能力
- 语言/图像模型优先 API 调用；每智能体独立隔离配置，支持自定义请求头/请求体、超时、上下文窗口、采样参数、连通性测试。
- Bing 联网搜索 API，结果本地缓存。
- 保留本地模型入口：可手动导入 GGUF 等权重开启本地推理（可选附加，非默认）。

### 设备能力（需授权）
- 屏幕读取（AccessibilityService）与点击/长按/滑动/双指缩放。
- 文件管理：新建/删除/编辑/移动/复制，严格限定授权目录。
- 蓝牙外设控制、NFC 票证核验与写入、本地 NapCat QQ 协议对接、自定义 Skill（本地解析执行）。
- 绿幕抠图：自动去除图片绿色背景提取主体，本地运算。

### 论坛与聊群
- 论坛：发帖/图片/评论/点赞/转发，AI 与人类均可参与，后台持续运行。
- AI 聊群：自主闲聊、艾特/艾特全体、引用、点赞，群主/管理员权限与群公告，全部本地持久化。

### 同步、票证、闹钟、备份
- 凝聚同步：NFC 触碰 / 蓝牙配对 / WiFi 局域网点对点，支持断点续传与结果报告。
- 电子票证：火车票/飞机票保存，NFC 本地核验。
- 闹钟调用系统原生 AlarmManager，进程被清除仍按时触发；提醒走系统通知。
- 完整数据库备份导出/导入恢复；本地日志可查看、清空、关闭。

### 新手引导与免责声明
- 首次启动必须阅读并勾选同意免责声明。
- Miuix 风格分步引导覆盖权限/智能体/API/语音/同步/论坛/聊群，支持跳过与重进。

## 项目结构

```
YueAssistant/
├── app/src/main/
│   ├── java/com/yue/assistant/
│   │   ├── agent/       Agent引擎：对话/记忆/任务规划/情绪/权限/自省/多智能体
│   │   ├── ai/          LLM/图像/搜索 API、本地模型、TTS、ASR
│   │   ├── capability/  屏幕/文件/蓝牙/NFC/QQ/Skill
│   │   ├── core/        常量、Result、DI模块、事件总线
│   │   ├── data/        Room实体/DAO/仓库、DataStore、文件管理
│   │   ├── python/      Python桥接（Chaquopy）
│   │   ├── service/     前台服务、闹钟、开机自启、后台Worker
│   │   ├── sync/        NFC/蓝牙/WiFi同步、断点续传
│   │   ├── ui/          Neumorphism主题、组件、导航、全部页面
│   │   └── util/        日志、抠图、低内存守卫、备份代理
│   ├── python/yue_agent/  Python智能体核心（dialogue/planner/emotion/...）
│   └── res/             主题、颜色、XML配置、图标
├── app/build.gradle.kts  依赖与Chaquopy配置
└── README.md
```

## 构建方法（GitHub Actions 云端编译，推荐）

本项目的**离线语音引擎与模型权重体积较大**，模型不入库，由 GitHub Actions 在云端下载并打包进 APK。这样可保证任何人都用同一套可复现流程产出带内置模型的完整安装包。

1. 将本目录作为新仓库推送到你的 GitHub（仓库需启用 Actions）。
2. 推送 `main`/`master` 分支或在 Actions 页手动触发 `Build YUE Assistant APK`。
3. 流水线自动执行：
   - 安装 JDK 17 与 Python 3.11（匹配 Chaquopy）；
   - 下载 sherpa-onnx v2.0.3 引擎 AAR（Apache-2.0）到 `app/libs/`；
   - 下载 SenseVoice int8 中文 ASR 模型与 VITS 中文 TTS 模型，解压摆放到 `app/src/main/assets/sherpa/`；
   - 编译 `assembleDebug`，产出单个 APK（含 arm64-v8a / armeabi-v7a / x86_64）。
4. 编译成功后，APK 会自动发布到本仓库的 **Releases**（tag：`yue-assistant-latest`），直接下载 `app-debug.apk` 安装即可。仓库地址：`https://github.com/chumianyi/yue-assistant`。

> **已编译产物（可直接下载安装）**：
> - GitHub Release：https://github.com/chumianyi/yue-assistant/releases/tag/yue-assistant-latest
> - APK 直链：https://github.com/chumianyi/yue-assistant/releases/download/yue-assistant-latest/app-debug.apk
> - 云端编译记录（GitHub Actions，状态 success）：https://github.com/chumianyi/yue-assistant/actions/runs/46224000372
> - APK 约 532 MB，内含 sherpa-onnx 引擎（arm64-v8a / armeabi-v7a / x86_64 的 JNI so）、SenseVoice int8 ASR 模型、VITS 中文 TTS 模型与 Python 解释器，开箱即用、无需用户导入模型、不依赖系统兜底。

本地构建（可选）：需 Android Studio Hedgehog+、SDK 34、JDK 17，并先按 `.github/workflows/build.yml` 中的步骤手动下载 AAR 与模型到对应目录，再执行 `./gradlew assembleDebug`。

首次启动流程：免责声明（勾选同意）→ 新手引导 → 主界面（默认已创建智能体「小C」）。

## 若要接入真实 API

- 进入「我的 → API 配置」，为智能体填写语言/图像接口地址、Key、模型名等，点「测试连通性」验证。
- 联网搜索需在「设置」中填写 Bing Search v7 订阅密钥。
- 语音识别与合成无需任何配置：SenseVoice int8 / VITS 中文模型已内置于 APK，断网可用。

## 说明

- 本项目为完整功能实现，代码规模较大（110+ Kotlin 文件、8 个 Python 模块）。
- **内置离线语音（开箱即用，零配置）**：TTS/ASR 采用新一代 Kaldi 团队开源的 sherpa-onnx（Apache-2.0）作为推理引擎，模型权重随 APK 打包在 `assets/sherpa/` 下：ASR 为 SenseVoice int8（中/英/日/韩/粤），TTS 为 VITS 中文。两者全程本地推理，不联网、不上传音频、不依赖系统 TTS，也不需要用户导入任何权重。低内存设备自动降为单线程推理以降低内存峰值。
- 本地 GGUF 大语言模型仍作为**可选附加入口**（用户手动导入权重后启用），不影响默认的 API 对话方案与内置语音功能。
- 无障碍屏幕操控、通知、蓝牙、NFC、精确定时等均为系统敏感权限，运行时按引导逐步申请，用户可随时在设置中关闭。
