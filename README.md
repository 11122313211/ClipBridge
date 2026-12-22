# ClipBridge

> 纯离线、零联网权限的 Android 本地剪贴板管理器与跨输入法迁移工具（Jetpack Compose + Material 3）

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Release](https://img.shields.io/github/v/release/11122313211/ClipBridge)](https://github.com/11122313211/ClipBridge/releases)
[![Android CI](https://github.com/11122313211/ClipBridge/actions/workflows/android-ci.yml/badge.svg)](https://github.com/11122313211/ClipBridge/actions/workflows/android-ci.yml)

## 为什么做 ClipBridge？

手机更换输入法（讯飞、搜狗、百度、微信输入法、Gboard、三星键盘、小米澎湃 OS 超级小爱输入法）时，剪贴板历史和常用语往往彼此隔离、无法导出；同时系统自带剪贴板普遍存在条目上限、超时清空（如 Gboard 1 小时过期）或单条字数截断（如小米 `com.miui.phrase` 5000 字上限）等问题。

**ClipBridge** 提供一个 100% 本地离线、轻量无后台耗电的剪贴板中枢：既能无 Root 完成跨输入法历史迁移，也能作为日常高频使用的智能剪贴板管理器。

## 与同类项目的边界

ClipBridge 的定位是**单机本地剪贴板存档与输入法迁移工具**，不是跨设备同步工具：

| 类型 | 与 ClipBridge 的关系 |
|---|---|
| 系统剪贴板 | 系统剪贴板始终是唯一真源；ClipBridge 只保存用户可见历史，并遵守 Android 10+ 前台读取限制 |
| 局域网 / Wi-Fi / 蓝牙跨设备剪贴板同步 | **不属于本项目范围**。ClipBridge 不申请任何联网权限 |
| 输入法自带剪贴板 | ClipBridge 提供迁移桥接，不替代、不内置输入法 |
| 云剪贴板 / 云笔记 | **不属于本项目范围**。无账号、无云端、无遥测 |
| 密码管理器 | 不适用。ClipBridge 不是秘密保管工具，敏感内容请使用专用密码管理器 |

完整边界定义见 [docs/BOUNDARIES.md](docs/BOUNDARIES.md)。

## 核心特性（v4.5.0）

### 1. 通用剪贴板管理与离线语义识别

- **前台自动收录**：适配 Android 10+ 剪贴板隐私策略，切回 App 时自动收录刚复制的内容，零后台常驻耗电。
- **离线预编译正则分类**：本地自动识别链接域名、短信验证码（OTP）、代码片段、邮箱与长文本。
- **场景化快捷操作**：点击验证码标签一键仅复制数字码；链接条目一键直开浏览器；支持全文搜索、置顶收藏、编辑与分享。

### 2. 自我归档引擎、安全回收站与滚动快照

- **自我归档策略（可按需开关）**：超过 24 小时的未置顶验证码自动归档；超过 30 天或活跃数超出 120 条的旧普通历史自动归档（置顶收藏永不自动归档）。
- **30 天安全回收站**：删除先软删除入回收站，30 天内随时一键恢复，超时自动清理。
- **本地滚动快照**：按天自动保留最近 7 份沙盒快照，清空全部前自动留档，支持一键无损回滚。
- **跨设备离线备份**：支持导出 / 恢复 JSON（向下兼容 v1–v4 备份），以及导出 Markdown (.md) 与纯文本 (.txt)。

### 3. 跨输入法无感迁移工作台

- **点选直传靶场**：顶部吸顶输入框防软键盘遮挡，在旧输入法剪贴板中点一条即实时去重收录并写入系统剪贴板（支持图片附件离线保存与一键撤销）。
- **逆序自动回放**：按时间逆序以可调间隔批量写入系统剪贴板，让目标输入法按原始顺序完整收录；超 5000 字可选自动分段防截断。
- **手动步进与常用语导入**：支持逐条步进写入；小米澎湃 OS 机型自动启用 `com.miui.phrase` 常用语直达通道。

### 4. 多机型与全屏形态适配

- **6 大 ROM 阵营自动适配**：自动识别小米 HyperOS/MIUI、华为鸿蒙/荣耀 MagicOS、OPPO ColorOS/一加/真我、vivo OriginOS/iQOO、三星 One UI 及 Pixel/原生 Android，匹配对应默认回放间隔、分段策略与受限设置引导路径。
- **多形态响应式布局**：折叠屏展开态 / 平板 / 宽横屏（≥ 640dp）自动切换双列卡片网格；紧凑小屏（< 380dp）或大字号模式（≥ 115%）统计概览自动切为 2×2 网格防截断；支持 `resizeableActivity` 与 `configChanges`，旋转、折叠展开、分屏/小窗拖拽不销毁页面、不中断回放。
- **OLED 深色模式与隐私防窥**：支持跟随系统 / 浅色 / 深色三档外观切换；Android 13+ 复制验证码自动标记 `ClipDescription.EXTRA_IS_SENSITIVE`，防止系统剪贴板浮窗明文泄露。

## 权限与隐私边界

ClipBridge 在 `AndroidManifest.xml` 中**不申请 `INTERNET`、`ACCESS_NETWORK_STATE` 或 `QUERY_ALL_PACKAGES` 权限**，所有剪贴板文本、快照与偏好均仅保存在应用私有沙盒中。

- **默认零权限**：安装后即可使用手动剪贴板管理，无需联网、无需账号。
- **可选无障碍服务**：仅在用户主动开启时，用于跨输入法批量采集与小米常用语导入；服务只响应明确操作，不做联网上传。
- **包可见性白名单**：`<queries>` 仅声明 README 中列出的主流输入法包名，不申请全量应用可见性。
- **本地导出**：JSON / Markdown / TXT 仅在用户主动导出时写入用户选择的位置。

你可以用 `aapt2` 核验任意发行版 APK 的权限清单：

```bash
aapt2 dump badging ClipBridge-v4.5.0-release.apk | grep uses-permission
```

预期仅输出系统默认的非导出广播权限：

```text
uses-permission: name='com.clipbridge.imemigrator.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'
```

## 安装

前往 [GitHub Releases](https://github.com/11122313211/ClipBridge/releases) 下载最新 APK：

- 最低系统：Android 8.0（API 26）
- 目标系统：Android 15（API 35）
- 安装方式：侧载 APK（GitHub Releases 分发，不通过应用商店）
- 签名校验：`apksigner verify --print-certs ClipBridge-v4.5.0-release.apk`

## 构建

### 环境要求

- JDK 17
- Android SDK Platform 35 & Build-Tools 35.0.0
- Gradle Wrapper 已包含（Gradle 8.9）

### 本地构建 Debug APK

Windows PowerShell：

```powershell
.\gradlew.bat assembleDebug
```

macOS / Linux：

```bash
./gradlew assembleDebug
```

### 构建已签名 Release APK

先把签名材料放入本机安全目录（**不要提交到仓库**），再设置四个环境变量：

```powershell
$env:CB_KEYSTORE_PATH = "D:\keys\clipbridge-release.jks"
$env:CB_KEYSTORE_PASS = "<store-password>"
$env:CB_KEY_ALIAS = "clipbridge"
$env:CB_KEY_PASS = "<key-password>"
.\gradlew.bat assembleRelease
```

未设置完整签名变量时，`assembleRelease` 仍可产出**未签名** APK；正式发布必须使用原始签名证书，签名指纹与密钥保管要求见 [docs/MAINTENANCE.md](docs/MAINTENANCE.md)。

## 目录结构

```text
app/src/main/java/com/clipbridge/imemigrator/
├── core/
│   ├── ClipboardReplayEngine.kt    # 逆序回放与超长分段引擎
│   ├── DeviceProfile.kt            # 6 大 ROM / 屏幕形态 / 系统能力检测
│   └── MigrationBridge.kt          # 状态与无障碍桥接
├── data/
│   ├── ClipModels.kt               # 条目、归档策略与用户偏好模型
│   ├── ClipRepository.kt           # 异步离线仓库、自我归档、回收站与快照
│   └── SmartClassifier.kt          # 离线预编译正则语义识别器
├── service/
│   └── ClipAccessibilityService.kt # 可选无障碍自动滚屏采集/常用语录入
└── ui/
    ├── MainActivity.kt             # Compose 主界面与响应式适配
    └── theme/Theme.kt              # 动态浅色 / OLED 深色主题系统
```

## 维护与治理

| 文档 | 内容 |
|---|---|
| [AGENTS.md](AGENTS.md) | 代理/自动化维护本仓库时的执行边界、禁止项与交付规则 |
| [GOVERNANCE.md](GOVERNANCE.md) | 角色、决策权与 A0–A3 放权等级 |
| [docs/BOUNDARIES.md](docs/BOUNDARIES.md) | 产品边界、权限边界、数据边界与平台边界 |
| [docs/MAINTENANCE.md](docs/MAINTENANCE.md) | 维护节奏、发布流程、版本与签名密钥管理 |
| [docs/ROADMAP.md](docs/ROADMAP.md) | 维护改进计划与优先级 |
| [CONTRIBUTING.md](CONTRIBUTING.md) | 贡献与 PR 流程 |
| [SECURITY.md](SECURITY.md) | 漏洞报告与安全边界 |

## 技术栈

| 维度 | 选型 |
|---|---|
| 语言与 UI | Kotlin 2.0 + Jetpack Compose (BOM 2024.12.01) + Material 3 |
| 架构与存储 | `StateFlow` 响应式状态 + `Dispatchers.IO` 防抖原子落盘（零主线程 I/O） |
| 适配目标 | `minSdk 26` (Android 8.0) / `targetSdk 35` (Android 15) |
| 构建优化 | R8 全量代码混淆与资源压缩 |

## 开源协议

本项目采用 [MIT License](LICENSE) 开源，欢迎提交 Issue 与 Pull Request。
